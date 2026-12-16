package wasdi.shared.queryexecutors.noaaNcei;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.json.JSONObject;

import wasdi.shared.queryexecutors.PaginatedQuery;
import wasdi.shared.queryexecutors.QueryExecutor;
import wasdi.shared.utils.JsonUtils;
import wasdi.shared.utils.log.WasdiLog;
import wasdi.shared.viewmodels.search.QueryResultViewModel;
import wasdi.shared.viewmodels.search.QueryViewModel;

public class QueryExecutorNoaaNcei extends QueryExecutor {

    String m_sNoaaNceiBaseUrl;
    String m_sStationsFilePath;

    public QueryExecutorNoaaNcei() {
        m_oQueryTranslator = new QueryTranslatorNoaaNcei();
        m_oResponseTranslator = new ResponseTranslatorNoaaNcei();
    }

    @Override 
    public void init() {
        try {
            m_sNoaaNceiBaseUrl = this.m_oDataProviderConfig.link;
			JSONObject oAppConf = JsonUtils.loadJsonFromFile(m_sParserConfigPath);
			m_sStationsFilePath = oAppConf.getString("stationsListFilePath");
		}
		catch (Exception oEx) {
			WasdiLog.debugLog("QueryExecutorNoaaNcei.init: exception reading parser config file " + m_sParserConfigPath);
		}	

    }

    @Override
	public String getUriFromProductName(String sProduct, String sProtocol, String sOriginalUrl, String sPlatform) {
		if (sProduct.toLowerCase().startsWith("ghcnh")) {
			return sOriginalUrl;
		}
		return null;
	}


    @Override
    public int executeCount(String sQuery) {
        int iCount = -1;

        try {

            WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. Received query: " + sQuery);
		
		    QueryViewModel oQueryVM = m_oQueryTranslator.parseWasdiClientQuery(sQuery);
		
            if (!m_asSupportedPlatforms.contains(oQueryVM.platformName)) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. Plaform not supported for query: " + sQuery);
                return iCount;
            }

            String sYear = oQueryVM.polarisation;

            if (Integer.parseInt(sYear) < 1718 ||  Integer.parseInt(sYear) > Year.now().getValue()) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. Invalid year " + sYear);
                return iCount;
            }

            if (oQueryVM.north == null || oQueryVM.west == null || oQueryVM.south == null || oQueryVM.east == null) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. No bbox selected");
                return iCount;
            }

            List<NoaaStation> oStations = getStations(oQueryVM.north, oQueryVM.west, oQueryVM.south, oQueryVM.east);
            WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. Found stations: " + oStations.size());
            
            iCount = oStations.size();
            
        }
        catch (Exception oEx) {
            WasdiLog.errorLog("QueryExecutorNoaaNcei.executeCount. Exception", oEx);
        }

        return iCount;
    }

    @Override
    public List<QueryResultViewModel> executeAndRetrieve(PaginatedQuery oQuery, boolean bFullViewModel) {
        try {

            String sQuery = oQuery.getQuery();
            QueryViewModel oQueryVM = m_oQueryTranslator.parseWasdiClientQuery(sQuery);

            if (!m_asSupportedPlatforms.contains(oQueryVM.platformName)) {
                WasdiLog.debugLog("QueryExecutorMeteoGate.executeCount. Plaform not supported by the data provider for query: " + sQuery);
                return null;
            }

            String sYear = oQueryVM.polarisation;

            if (Integer.parseInt(sYear) < 1718 ||  Integer.parseInt(sYear) > Year.now().getValue()) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. Invalid year " + sYear);
                return null;
            }

            if (oQueryVM.north == null || oQueryVM.west == null || oQueryVM.south == null || oQueryVM.east == null) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. No bbox selected");
                return null;
            }

            String sObservation = oQueryVM.productType;

            if (sObservation == null || sObservation.isBlank()) {
                WasdiLog.debugLog("QueryExecutorNoaaNcei.executeCount. No observation specified");
                return null;
            }

            int iOffset = Integer.parseInt(oQuery.getOffset());
            int iLimit = Integer.parseInt(oQuery.getLimit());

            int iStart = iOffset;
            int iEnd = iStart + iLimit;

            String sFormat = oQueryVM.sensorMode;

            List<NoaaStation> oStations = getStations(oQueryVM.north, oQueryVM.west, oQueryVM.south, oQueryVM.east);

            oStations = oStations.subList(iStart, Math.min(iEnd, oStations.size()));

            return oStations.stream()
                    .map(oStation -> buildResult(oStation, sYear, sFormat, sObservation))
                    .collect(Collectors.toList());

        } catch (Exception oEx) {
            WasdiLog.errorLog("QueryExecutorNoaaNcei.executeAndRetrieve. Exception", oEx);
        }
        return null;
    }

    private QueryResultViewModel buildResult(NoaaStation oStation, String sYear, String sFormat, String sObservation) {
        String sHyperlink = m_sNoaaNceiBaseUrl;
        if (!sHyperlink.endsWith("/")) sHyperlink += "/";
        sHyperlink += "access/by-year/%s/psv/GHCNh_%s_%s.psv".formatted(sYear, oStation.getId(), sYear);

        String sTitle = "GHCNh_%s_%s_%s_%s.%s".formatted(oStation.getId(), oStation.getName(), sYear, sObservation, sFormat).replace("/", "-");
        String sLink = "%s;%s;%s;%s".formatted(sHyperlink, sFormat, sTitle, sObservation);
        String sLatLonPoint ="POINT(" + oStation.getLongitude() + " " + oStation.getLatitude() + ")";

        QueryResultViewModel oResult = new QueryResultViewModel();
        oResult.setTitle(sTitle);
        oResult.setId(sTitle);
        oResult.setLink(sLink);
        oResult.setLatLonPoint(sLatLonPoint);
        oResult.setProvider("NOAA_NCEI");
        oResult.setPlatform("NOAA_NCEI");
        oResult.setSummary("Station " + oStation.getName());
        return oResult;
    }



    private List<NoaaStation> getStations(Double dNorth, Double dWest, Double dSouth, Double dEast) {
        List<NoaaStation> oStations = new ArrayList<>();

        if (m_sStationsFilePath == null || m_sStationsFilePath.trim().isEmpty()) {
            WasdiLog.warnLog("QueryExecutorNoaaNcei.getStations: stations file path is null or empty");
            return oStations;
        }


        try (BufferedReader reader = new BufferedReader(new FileReader(m_sStationsFilePath))) {
            String sLine;
            while ((sLine = reader.readLine()) != null) {
                if (sLine.length() < 41) {
                    WasdiLog.debugLog("QueryExecutorNoaaNcei.getStations: station line is too short: " + sLine);
                    continue;
                }

                String sId = extractField(sLine, 0, 11);
                String sLatitudeStr = extractField(sLine, 12, 20);
                String sLongitudeStr = extractField(sLine, 21, 30);
                String sState = extractField(sLine, 38, 40);
                String sName = extractField(sLine, 41, 71);

                try {
                    double dLatitude = Double.parseDouble(sLatitudeStr);
                    double dLongitude = Double.parseDouble(sLongitudeStr);

                    if (isWithinBbox(dLatitude, dLongitude, dNorth, dWest, dSouth, dEast)) {
                        NoaaStation oStation = new NoaaStation(sId, dLatitude, dLongitude, sState, sName);
                        oStations.add(oStation);
                    }
                } catch (NumberFormatException e) {
                    WasdiLog.debugLog("QueryExecutorNoaaNcei.getStations: unable to parse latitude or longitude for line: " + sLine);
                }
            }
        } catch (IOException e) {
            WasdiLog.errorLog("QueryExecutorNoaaNcei.getStations: error reading file " + m_sStationsFilePath, e);
        }

        return oStations;
    }

    private String extractField(String sLine, int iStartIndex, int iEndIndex) {
        if (iStartIndex >= sLine.length()) {
            return "";
        }
        int iActualEnd = Math.min(iEndIndex, sLine.length());
        return sLine.substring(iStartIndex, iActualEnd).trim();
    }

    private boolean isWithinBbox(double dLatitude, double dLongitude, double dNorth, double dWest, double dSouth, double dEast) {
        return dLatitude >= dSouth && dLatitude <= dNorth && dLongitude >= dWest && dLongitude <= dEast;
    }
    
}
