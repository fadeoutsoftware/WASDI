package wasdi.shared.viewmodels.aimodels;

import java.util.ArrayList;
import java.util.List;

import wasdi.shared.business.aimodels.AITrainingProcessor;
import wasdi.shared.business.aimodels.ProcessorParam;

public class AIProjectViewModel {
	
	private String name;
	private String description;
	private String workspaceId;
	private String baseModel;
	private String sourceType = "UPLOAD";
	private String gitRepositoryUrl;
	private String zipFile;
	private String gpuProfile;
	private int timeout;
	private boolean paramsAsEnv;
	private boolean paramsAsArgs;
	private boolean paramsAsJson;
	
	List<ParamViewModel> params = new ArrayList<>();

	/**
	 * Map project data to a processor. Identity and ownership are set by the API.
	 */
	public AITrainingProcessor toProcessor() {
		AITrainingProcessor oProcessor = new AITrainingProcessor();
		oProcessor.setName(getName());
		oProcessor.setDescription(getDescription());
		oProcessor.setLinkedWorkspaceId(getWorkspaceId());
		oProcessor.setBaseModel(getBaseModel());
		oProcessor.setSourceType(getSourceType());
		oProcessor.setGitRepositoryUrl(getGitRepositoryUrl());
		oProcessor.setTimeoutMs(getTimeout() > 0 ? getTimeout() * 60000L : -1L);
		oProcessor.setParamsAsEnv(isParamsAsEnv());
		oProcessor.setParamsAsArgs(isParamsAsArgs());
		oProcessor.setParamsAsJson(isParamsAsJson());
		oProcessor.getHwRequirements().setGpuPreferenence(getGpuProfile());

		List<ProcessorParam> aoParams = new ArrayList<>();
		if (getParams() != null) {
			for (ParamViewModel oParamViewModel : getParams()) {
				ProcessorParam oParam = new ProcessorParam();
				oParam.setName(oParamViewModel.getName());
				oParam.setType(oParamViewModel.getType());
				oParam.setValue(oParamViewModel.getValue());
				aoParams.add(oParam);
			}
		}
		oProcessor.setParams(aoParams);
		return oProcessor;
	}

	/**
	 * Map processor fields, converting the timeout to minutes.
	 * The ZIP file is not stored on the processor.
	 */
	public static AIProjectViewModel fromProcessor(AITrainingProcessor oProcessor) {
		java.util.Objects.requireNonNull(oProcessor, "AI training processor is required");

		AIProjectViewModel oViewModel = new AIProjectViewModel();
		oViewModel.setName(oProcessor.getName());
		oViewModel.setDescription(oProcessor.getDescription());
		oViewModel.setWorkspaceId(oProcessor.getLinkedWorkspaceId());
		oViewModel.setBaseModel(oProcessor.getBaseModel());
		oViewModel.setSourceType(oProcessor.getSourceType());
		oViewModel.setGitRepositoryUrl(oProcessor.getGitRepositoryUrl());
		oViewModel.setTimeout(Math.toIntExact(oProcessor.getTimeoutMs() / 60000L));
		oViewModel.setParamsAsEnv(oProcessor.isParamsAsEnv());
		oViewModel.setParamsAsArgs(oProcessor.isParamsAsArgs());
		oViewModel.setParamsAsJson(oProcessor.isParamsAsJson());

		if (oProcessor.getParams() != null) {
			for (ProcessorParam oParam : oProcessor.getParams()) {
				ParamViewModel oParamViewModel = new ParamViewModel();
				oParamViewModel.setName(oParam.getName());
				oParamViewModel.setType(oParam.getType());
				oParamViewModel.setValue(oParam.getValue());
				oViewModel.getParams().add(oParamViewModel);
			}
		}

		if (oProcessor.getHwRequirements() != null) {
			oViewModel.setGpuProfile(oProcessor.getHwRequirements().getGpuPreferenence());
		}

		return oViewModel;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getWorkspaceId() {
		return workspaceId;
	}

	public void setWorkspaceId(String workspaceId) {
		this.workspaceId = workspaceId;
	}

	public String getBaseModel() {
		return baseModel;
	}

	public void setBaseModel(String baseModel) {
		this.baseModel = baseModel;
	}

	public String getSourceType() {
		return sourceType;
	}

	public void setSourceType(String sourceType) {
		this.sourceType = sourceType;
	}

	public String getGitRepositoryUrl() {
		return gitRepositoryUrl;
	}

	public void setGitRepositoryUrl(String gitRepositoryUrl) {
		this.gitRepositoryUrl = gitRepositoryUrl;
	}

	public String getZipFile() {
		return zipFile;
	}

	public void setZipFile(String zipFile) {
		this.zipFile = zipFile;
	}

	public String getGpuProfile() {
		return gpuProfile;
	}

	public void setGpuProfile(String gpuProfile) {
		this.gpuProfile = gpuProfile;
	}

	public int getTimeout() {
		return timeout;
	}

	public void setTimeout(int timeout) {
		this.timeout = timeout;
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

	public List<ParamViewModel> getParams() {
		return params;
	}

	public void setParams(List<ParamViewModel> params) {
		this.params = params;
	}

}
