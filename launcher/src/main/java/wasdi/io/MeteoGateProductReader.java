package wasdi.io;

import java.io.File;

import wasdi.shared.viewmodels.products.ProductViewModel;

/**
 * CsvProductReader
 */
public class MeteoGateProductReader extends TimeSeriesProductReader {

    public MeteoGateProductReader(File oProductFile) {
        super(oProductFile);
        m_sColumnSeparator = ",";
        m_sTimeColumn = "timestamp";
    }

}
