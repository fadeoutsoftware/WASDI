package wasdi.shared.business.aimodels;

import java.util.ArrayList;
import java.util.List;

import wasdi.shared.business.processors.Processor;

public class AITrainingProcessor extends Processor {
	
	private String baseModel;
	
	private String mlFlowId;
	
	private String containerRuntime;
	
	private boolean paramsAsEnv;
	
	private boolean paramsAsArgs;
	
	private boolean paramsAsJson;
	
	private List<ProcessorParam> params = new ArrayList<>();
	
	private String linkedWorkspaceId;

	public String getBaseModel() {
		return baseModel;
	}

	public void setBaseModel(String baseModel) {
		this.baseModel = baseModel;
	}

	public String getMlFlowId() {
		return mlFlowId;
	}

	public void setMlFlowId(String mlFlowId) {
		this.mlFlowId = mlFlowId;
	}

	public String getContainerRuntime() {
		return containerRuntime;
	}

	public void setContainerRuntime(String containerRuntime) {
		this.containerRuntime = containerRuntime;
	}

	public boolean isParamsAsEnv() {
		return paramsAsEnv;
	}

	public void setParamsAsEnv(boolean paramsAsEnv) {
		this.paramsAsEnv = paramsAsEnv;
	}

	public boolean isParamsAsArgs() {
		return paramsAsArgs;
	}

	public void setParamsAsArgs(boolean paramsAsArgs) {
		this.paramsAsArgs = paramsAsArgs;
	}

	public boolean isParamsAsJson() {
		return paramsAsJson;
	}

	public void setParamsAsJson(boolean paramsAsJson) {
		this.paramsAsJson = paramsAsJson;
	}

	public String getLinkedWorkspaceId() {
		return linkedWorkspaceId;
	}

	public void setLinkedWorkspaceId(String linkedWorkspaceId) {
		this.linkedWorkspaceId = linkedWorkspaceId;
	}

	public List<ProcessorParam> getParams() {
		return params;
	}

	public void setParams(List<ProcessorParam> params) {
		this.params = params;
	}
}
