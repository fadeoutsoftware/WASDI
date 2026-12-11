package wasdi.io;

import java.io.File;

import wasdi.shared.viewmodels.products.ProductViewModel;

/**
 * CsvProductReader
 */
public class CsvProductReader extends TimeSeriesProductReader {

    public CsvProductReader(File oProductFile) {
        super(oProductFile);
        m_sColumnSeparator = ",";
        m_sTimeColumn = "timestamp";
    }


    public static void main(String[] args) throws Exception {
        File oFile = new File("C:/Users/valentina.leone/Downloads/output.csv");
        CsvProductReader oReader = new CsvProductReader(oFile);
        ProductViewModel oView = oReader.getProductViewModel();
        System.out.println(oReader.getProductBoundingBox());
    }

}
