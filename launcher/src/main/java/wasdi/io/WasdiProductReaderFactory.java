package wasdi.io;

import java.io.File;
import java.io.IOException;

import wasdi.shared.queryexecutors.jrc.ResponseTranslatorJRC;
import wasdi.shared.utils.MissionUtils;
import wasdi.shared.utils.WasdiFileUtils;
import wasdi.shared.utils.ZipFileUtils;
import wasdi.shared.utils.log.WasdiLog;

public class WasdiProductReaderFactory {
	
	private WasdiProductReaderFactory() {
		
	};
	
	public static WasdiProductReader getProductReader(File oFile) {
		if (oFile == null) {
			return null;
		}
		
		if(WasdiFileUtils.isShapeFile(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Shape File Reader for " + oFile.getName());
			return new ShapeProductReader(oFile);
		}
		
		if (WasdiFileUtils.isShapeFileZipped(oFile.getAbsolutePath(), 100)) {
            WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Zipped Shape File, must be unzipped");
            ZipFileUtils oZipExtractor = new ZipFileUtils();
            
            try {
				oZipExtractor.unzip(oFile.getCanonicalPath(), oFile.getParent());
	            WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Unzip done");
	            
	            WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Shape File Reader for " + oFile.getName());
	            return new ShapeProductReader(oFile);
				
			} catch (IOException e) {
				WasdiLog.errorLog("WasdiProductReaderFactory.getProductReader: Exception unzipping shape file");
				
			} catch (Exception e) {
				WasdiLog.errorLog("WasdiProductReaderFactory.getProductReader: Exception unzipping shape file");
			}
		}
		
		if (oFile.getName().toLowerCase().endsWith("vrt")) { 
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating VRT File Reader for " + oFile.getName());
			return new VrtProductReader(oFile);
		}
		
		if (MissionUtils.isSentinel5PFile(oFile)) { 
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating S5P File Reader for " + oFile.getName());
			return new Sentinel5ProductReader(oFile);
		}

		if (MissionUtils.isGpmZipFile(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating GPM File Reader for " + oFile.getName());
			return new GpmZipProductReader(oFile);
		}

		if (oFile.getName().toLowerCase().startsWith("adaptor.mars.internal") || oFile.getName().toLowerCase().contains("era5") || oFile.getName().toLowerCase().contains("cams")) {
			
			if (oFile.getName().toLowerCase().endsWith(".netcdf")) {
				WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating CDS NefCDF File Reader for " + oFile.getName());
				return new CdsNetcdfProductReader(oFile);
			} 
			else if (oFile.getName().toLowerCase().endsWith(".grib")) {
				WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating CDS GRIB File Reader for " + oFile.getName());
				return new CdsGribProductReader(oFile);
			} 
			else if (oFile.getName().toLowerCase().endsWith(".netcdf_zip")) {
				WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating ADS NetCDF File Reader for " + oFile.getName());
				return new AdsNetcdfZipProductReader(oFile);
			}
		}
		
		if(MissionUtils.isSentinel3Product(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating S3 File Reader for " + oFile.getName());
			return new Sentinel3ProductReader(oFile);
		}

		if (MissionUtils.isSentinel1Product(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating S1 File Reader for " + oFile.getName());
			return new Sentinel1ProductReader(oFile);
		}

		if (MissionUtils.isSentinel2Product(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating S2 File Reader for " + oFile.getName());
			return new Sentinel2ProductReader(oFile);
		}
		
		if (MissionUtils.isSentinel6File(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating S6 File Reader for " + oFile.getName());
			return new Sentinel6ProductReader(oFile);
		}
		
		if (MissionUtils.isLandsat5File(oFile)  || MissionUtils.isLandsat7File(oFile) || oFile.getName().toUpperCase().startsWith("LC08_L2SP_")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Landsat File Reader for " + oFile.getName());
			return new LandsatProductReader(oFile);
		}

		if (oFile.getName().toLowerCase().startsWith("meteogate_") && oFile.getName().toLowerCase().endsWith(".csv")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating CSV File Reader for MeteoGate file" + oFile.getName());
			return new MeteoGateProductReader(oFile);
		}

		if (oFile.getName().toLowerCase().startsWith("ghcnh_")) {
			if (oFile.getName().toLowerCase().endsWith(".psv")) {
				WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating PSV File Reader for file" + oFile.getName());
				return new PsvProductReader(oFile);
			}
			if (oFile.getName().toLowerCase().endsWith(".csv")) {
				return new GHCNhProductReader(oFile);
			}
		}


		if (WasdiFileUtils.isDocumentFormatFile(oFile)) { 
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Documents File Reader for " + oFile.getName());
			return new DocumentFormatsProductReader(oFile);
		}
		
		if (WasdiFileUtils.isImageFile(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Images File Reader for " + oFile.getName());
			return new ImagesProductReader(oFile);
		}

		if (oFile.getName().toLowerCase().endsWith(".hdf")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Modis File Reader for " + oFile.getName());
			return new ModisProductReader(oFile);
		}
		
		if (oFile.getName().toLowerCase().endsWith(".h5")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating HDF File Reader for " + oFile.getName());
			return new HDFProductReader(oFile);
		}
		
		if (oFile.getName().toUpperCase().startsWith(ResponseTranslatorJRC.s_sFileNamePrefix) && oFile.getName().endsWith(".zip")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating GHSL Tiles File Reader for " + oFile.getName());
			return new GHSLTilesProductReader(oFile);
		}
		
		if (oFile.getName().startsWith("SPEI") || oFile.getName().startsWith("https://SPEI")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating SPEI File Reader for " + oFile.getName());
			return new BigBangProductReader(oFile);
		}
		
		if (oFile.getName().endsWith(".pth") || oFile.getName().endsWith(".pt")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating PyTorchModel File Reader for " + oFile.getName());
			return new PyTorchModelReader(oFile);
		}
		
		if (oFile.getName().endsWith(".hdr") || oFile.getName().endsWith(".bil")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating ESRI HDR File Reader for " + oFile.getName());
			return new EsriHDRLightReader(oFile);
		}
		
		if (oFile.getName().startsWith("MeteOcean_")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating MeteOcean file reader for " + oFile.getName());
			return new MeteOceanProductReader(oFile);
		}
		
		if (oFile.getName().toUpperCase().startsWith("TRWSI_") 
					|| oFile.getName().toUpperCase().startsWith("SWSI_")
					|| oFile.getName().toUpperCase().startsWith("GWU_SW_")
					|| oFile.getName().toUpperCase().startsWith("ET_SW_")
					|| oFile.getName().toUpperCase().startsWith("ET_TIR_")) {
			if (oFile.getName().toLowerCase().endsWith(".zip")) {
				WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating TERESA zip File Reader for " + oFile.getName());
				return new TeresaZipFileReader(oFile);
			}
				
		}
		
		if (oFile.getName().toLowerCase().endsWith(".nc")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating CM NetCDF File Reader for " + oFile.getName());
			return new CmNcProductReader(oFile);
		}
		
		if (MissionUtils.isGeoPackageFile(oFile)) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating GPKG File Reader for " + oFile.getName());
			return new GpkgProductReader(oFile);			
		}

		if (oFile.getName().toLowerCase().endsWith(".tif") || oFile.getName().toLowerCase().endsWith(".tiff")) {
			WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating GeoTIFF File Reader for " + oFile.getName());
			return new GeoTiffProductReader(oFile);
		}

		WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating SNAP File Reader for " + oFile.getName());
		SnapProductReader oSnapReader = new SnapProductReader(oFile);

		try {
			if (oSnapReader.getProductViewModel() != null) {
				return oSnapReader;
			}
		}
		catch (Throwable oEx) {
			WasdiLog.warnLog("WasdiProductReaderFactory.getProductReader: SNAP fallback failed for " + oFile.getName() + ", using UnknownProductReader");
		}

		WasdiLog.debugLog("WasdiProductReaderFactory.getProductReader: Creating Unknown File Reader for " + oFile.getName());
		return new UnknownProductReader(oFile);
	}
}
