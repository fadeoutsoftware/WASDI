package wasdi.shared.data.interfaces;

import java.util.List;

import wasdi.shared.business.aimodels.AIModel;

/**
 * Backend contract for AI models. IDs are supplied by the caller.
 */
public interface IAIModelsRepositoryBackend {

	/** @return true on insertion, false on invalid input or persistence error. */
	boolean insertAIModel(AIModel oAIModel);

	/** @return true if the ID matched an existing model, even if unchanged. */
	boolean updateAIModel(AIModel oAIModel);

	/** @return true if one model was deleted, false otherwise. */
	boolean deleteAIModel(String sId);

	/** @return the model, or null if not found. Persistence errors are propagated. */
	AIModel getAIModelById(String sId);

	/** @return models linked to the specified processors. */
	List<AIModel> getAIModelsByProcessorIds(List<String> asProcessorIds);
}
