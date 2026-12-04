package wasdi.shared.parameters;

import java.util.ArrayList;
import java.util.List;

import wasdi.shared.business.aimodels.ProcessorParam;

public class AIModelProcessorParameter extends ProcessorParameter {

	private List<ProcessorParam> m_aoParams = new ArrayList<>();

	public List<ProcessorParam> getParams() {
		return m_aoParams;
	}

	public void setParams(List<ProcessorParam> aoParams) {
		m_aoParams = aoParams;
	}
}
