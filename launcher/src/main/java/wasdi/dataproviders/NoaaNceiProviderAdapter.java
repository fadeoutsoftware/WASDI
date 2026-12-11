package wasdi.dataproviders;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import wasdi.shared.business.ProcessWorkspace;
import wasdi.shared.config.WasdiConfig;
import wasdi.shared.queryexecutors.Platforms;
import wasdi.shared.utils.log.WasdiLog;

public class NoaaNceiProviderAdapter extends ProviderAdapter {

    @Override
    protected void internalReadConfig() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'internalReadConfig'");
    }

    @Override
    public long getDownloadFileSize(String sFileURL) throws Exception {
        return 0;
    }

    @Override
    public String executeDownloadFile(String sFileURL, String sDownloadUser, String sDownloadPassword,
            String sSaveDirOnServer, ProcessWorkspace oProcessWorkspace, int iMaxRetry) throws Exception {
        Path oTemporaryFile = null;
        HttpURLConnection oConnection = null;
        try {
            
            if (sFileURL == null) {
                throw new IllegalArgumentException("File URL is null");
            }

            String[] asParts = sFileURL.split(";", -1);

            if (asParts.length != 4) {
                throw new IllegalArgumentException("Not enough parts provided");
            }

            String sTimeSeriesUrl = asParts[0].trim();
            String sOutputFormat = asParts[1].trim();
            String sFileName = asParts[2];
            String sObservation = asParts[3].trim();

            if (sObservation.isEmpty()) {
                throw new IllegalArgumentException("Observation prefix is empty"); 
            }

            if (!"csv".equalsIgnoreCase(sOutputFormat) && !"psv".equalsIgnoreCase(sOutputFormat)) {
                throw new IllegalArgumentException("Unsupported output format: " + sOutputFormat);
            }

            if (sSaveDirOnServer == null || sSaveDirOnServer.isBlank()) {
                throw new IllegalArgumentException("Save directory is empty");
            }

            if (sFileName.isBlank() || sFileName.contains("/") || sFileName.contains("\\")
                    || ".".equals(sFileName) || "..".equals(sFileName)) {
                throw new IllegalArgumentException("Output file name must be a non-empty file name without directories");
            }

            Path oSaveDirectory = Path.of(sSaveDirOnServer).toAbsolutePath().normalize();
            Path oOutputFile = oSaveDirectory.resolve(sFileName);
            Files.createDirectories(oSaveDirectory);

            URI oUri = URI.create(sTimeSeriesUrl);

            if (!"https".equalsIgnoreCase(oUri.getScheme()) && !"http".equalsIgnoreCase(oUri.getScheme())) {
                throw new IllegalArgumentException("Time series URL must use HTTP or HTTPS");
            }

            oConnection = (HttpURLConnection) oUri.toURL().openConnection();
            oConnection.setConnectTimeout(WasdiConfig.Current.connectionTimeout);
            oConnection.setReadTimeout(WasdiConfig.Current.readTimeout);
            int iResponseCode = oConnection.getResponseCode();
            if (iResponseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException("NOAA download returned HTTP " + iResponseCode);
            }

            char cSeparator = "csv".equalsIgnoreCase(sOutputFormat) ? ',' : '|';

            // download and filter columns in one pass
            try (BufferedReader oReader = new BufferedReader(
                    new InputStreamReader(oConnection.getInputStream(), StandardCharsets.UTF_8))) {
                String sHeader = oReader.readLine();
                if (sHeader == null) {
                    throw new IOException("NOAA response is empty");
                }
                if (sHeader.startsWith("\uFEFF")) {
                    sHeader = sHeader.substring(1);
                }
                String[] asHeaders = sHeader.split("\\|", -1);
                if (asHeaders.length < 11) {
                    throw new IOException("NOAA PSV header has fewer than 11 columns");
                }
                List<Integer> aiSelectedColumns = new ArrayList<>();
                List<Integer> aiExactObservationColumns = new ArrayList<>();
                boolean bObservationFound = false;
                for (int i = 0; i < asHeaders.length; i++) {
                    String sColumnName = asHeaders[i].trim();
                    boolean bMatchesObservation = sColumnName.startsWith(sObservation);
                    if (sColumnName.equals(sObservation)) {
                        aiExactObservationColumns.add(i);
                    } else if (i < 11 || bMatchesObservation) {
                        aiSelectedColumns.add(i);
                    }
                    bObservationFound |= bMatchesObservation;
                }
                if (!bObservationFound) {
                    throw new IOException("No NOAA columns start with observation prefix: " + sObservation);
                }
                aiSelectedColumns.addAll(aiExactObservationColumns);

                oTemporaryFile = Files.createTempFile(oSaveDirectory, "noaa-", ".tmp");
                try (BufferedWriter oWriter = Files.newBufferedWriter(oTemporaryFile, StandardCharsets.UTF_8)) {
                    writeSelectedRow(oWriter, asHeaders, aiSelectedColumns, cSeparator);
                    String sLine;
                    long lLineNumber = 1;
                    while ((sLine = oReader.readLine()) != null) {
                        lLineNumber++;
                        String[] asFields = sLine.split("\\|", -1);
                        if (asFields.length != asHeaders.length) {
                            throw new IOException("NOAA PSV column count differs from header at line " + lLineNumber);
                        }
                        writeSelectedRow(oWriter, asFields, aiSelectedColumns, cSeparator);
                    }
                }
            }
            Files.move(oTemporaryFile, oOutputFile, StandardCopyOption.REPLACE_EXISTING);
            WasdiLog.debugLog("NoaaNceiProviderAdapter.executeDownloadFile. File saved at " + oOutputFile);

            return oOutputFile.toString();

        } catch (Exception oEx) {
            WasdiLog.errorLog("NoaaNceiProviderAdapter.executeDownloadFile. Exception", oEx);
        } finally {
            if (oConnection != null) {
                oConnection.disconnect();
            }
            if (oTemporaryFile != null) {
                try {
                    Files.deleteIfExists(oTemporaryFile);
                } catch (IOException oEx) {
                    WasdiLog.errorLog("NoaaNceiProviderAdapter.executeDownloadFile. Unable to remove temporary file "
                            + oTemporaryFile, oEx);
                }
            }
        }

        return null;
    }

    private void writeSelectedRow(BufferedWriter oWriter, String[] asFields, List<Integer> aiSelectedColumns,
            char cSeparator) throws IOException {
        for (int i = 0; i < aiSelectedColumns.size(); i++) {
            if (i > 0) {
                oWriter.write(cSeparator);
            }
            String sValue = asFields[aiSelectedColumns.get(i)];
            if (cSeparator == ',' && (sValue.indexOf(',') >= 0 || sValue.indexOf('"') >= 0
                    || sValue.indexOf('\r') >= 0 || sValue.indexOf('\n') >= 0)) {
                oWriter.write('"');
                oWriter.write(sValue.replace("\"", "\"\""));
                oWriter.write('"');
            } else {
                oWriter.write(sValue);
            }
        }
        oWriter.write("\r\n");
    }

    @Override
    public String getFileName(String sFileURL, String sDownloadPath) throws Exception {
        if (sFileURL == null) {
            WasdiLog.warnLog("NoaaNceiProviderAdapter.getFileName. File url is null");
            return null;
        }

        if (!sFileURL.contains(";")) {
            WasdiLog.warnLog("NoaaNceiProviderAdapter.getFileName. File url does not contain ;");
            return null;
        }

        return sFileURL.split(";")[2];
    }

    @Override
    protected int internalGetScoreForFile(String sFileName, String sPlatformType) {
        if (sPlatformType.equals(Platforms.GHCNh)) {
            return DataProviderScores.DOWNLOAD.getValue();
        }
        return 0;
    }

    public static void main(String[] args) throws Exception {
        WasdiConfig.readConfig("C:\\temp\\wasdi\\wasdiLocalTESTConfig_develop.json");
        NoaaNceiProviderAdapter oAdapter = new NoaaNceiProviderAdapter();
        String sUrl = "https://www.ncei.noaa.gov/oa/global-historical-climatology-network/hourly/access/by-year/2021/psv/GHCNh_ITI0000LIMA_2021.psv;csv;GHCNh_ITI0000LIMA_AERITALIA-TORINO_2021.csv;temperature";
        String sDownloadPath = "C:\\Users\\valentina.leone\\Downloads";
        oAdapter.executeDownloadFile(sUrl, null, null, sDownloadPath, null, 0);
    }
    
}
