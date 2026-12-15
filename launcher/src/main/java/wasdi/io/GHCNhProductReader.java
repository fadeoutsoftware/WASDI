package wasdi.io;
import java.io.File;
public class GHCNhProductReader extends TimeSeriesProductReader{

    public GHCNhProductReader(File oProductFile) {
        super(oProductFile);
        m_sColumnSeparator = ",";
        m_sTimeColumn = "DATE";
    }
    
}
