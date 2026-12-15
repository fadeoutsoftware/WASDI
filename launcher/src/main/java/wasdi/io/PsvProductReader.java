package wasdi.io;

import java.io.File;

public class PsvProductReader extends TimeSeriesProductReader {

    public PsvProductReader(File oProductFile) {
        super(oProductFile);
        m_sColumnSeparator = "|";
        m_sTimeColumn = "DATE";
    }


}

