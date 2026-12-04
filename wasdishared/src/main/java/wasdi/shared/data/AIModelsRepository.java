package wasdi.shared.data;

import java.util.List;

import wasdi.shared.business.aimodels.AIModel;
import wasdi.shared.data.factories.DataRepositoryFactoryProvider;
import wasdi.shared.data.interfaces.IAIModelsRepositoryBackend;

public class AIModelsRepository {

	private final IAIModelsRepositoryBackend m_oBackend;

	public AIModelsRepository() {
		m_oBackend = DataRepositoryFactoryProvider.getFactory().createAIModelsRepository();
	}

	public boolean insertAIModel(AIModel oAIModel) {
		return m_oBackend.insertAIModel(oAIModel);
	}

	public boolean updateAIModel(AIModel oAIModel) {
		return m_oBackend.updateAIModel(oAIModel);
	}

	public boolean deleteAIModel(String sId) {
		return m_oBackend.deleteAIModel(sId);
	}

	public AIModel getAIModelById(String sId) {
		return m_oBackend.getAIModelById(sId);
	}

	public List<AIModel> getAIModelsByProcessorIds(List<String> asProcessorIds) {
		return m_oBackend.getAIModelsByProcessorIds(asProcessorIds);
	}
}
