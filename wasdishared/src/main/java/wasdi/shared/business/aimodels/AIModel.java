package wasdi.shared.business.aimodels;

public class AIModel {
	private String id;
	
	private String processorId;
	
	private String name;
	
	private String tag;
	
	private String path;
	
	private String mlFlowId;
	
	private String mlFlowRunId;
	
	private long lastUpdated;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getProcessorId() {
		return processorId;
	}

	public void setProcessorId(String processorId) {
		this.processorId = processorId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getTag() {
		return tag;
	}

	public void setTag(String tag) {
		this.tag = tag;
	}

	public String getPath() {
		return path;
	}

	public void setPath(String path) {
		this.path = path;
	}

	public String getMlFlowId() {
		return mlFlowId;
	}

	public void setMlFlowId(String mlFlowId) {
		this.mlFlowId = mlFlowId;
	}

	public String getMlFlowRunId() {
		return mlFlowRunId;
	}

	public void setMlFlowRunId(String mlFlowRunId) {
		this.mlFlowRunId = mlFlowRunId;
	}

	public long getLastUpdated() {
		return lastUpdated;
	}

	public void setLastUpdated(long lastUpdated) {
		this.lastUpdated = lastUpdated;
	}
}
