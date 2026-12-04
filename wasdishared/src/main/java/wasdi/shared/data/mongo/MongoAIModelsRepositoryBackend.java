package wasdi.shared.data.mongo;

import java.util.ArrayList;
import java.util.List;

import org.bson.Document;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.model.Filters;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;

import wasdi.shared.business.aimodels.AIModel;
import wasdi.shared.data.interfaces.IAIModelsRepositoryBackend;
import wasdi.shared.utils.Utils;
import wasdi.shared.utils.log.WasdiLog;

public class MongoAIModelsRepositoryBackend extends MongoRepository implements IAIModelsRepositoryBackend {

	public MongoAIModelsRepositoryBackend() {
		m_sThisCollection = "aimodels";
	}

	@Override
	public boolean insertAIModel(AIModel oAIModel) {
		if (oAIModel == null || Utils.isNullOrEmpty(oAIModel.getId())) {
			WasdiLog.errorLog("AIModelsRepository.insertAIModel: model and ID are required");
			return false;
		}

		try {
			String sJSON = s_oMapper.writeValueAsString(oAIModel);
			getCollection(m_sThisCollection).insertOne(Document.parse(sJSON));
			return true;
		} catch (JsonProcessingException | MongoException oEx) {
			WasdiLog.errorLog("AIModelsRepository.insertAIModel: exception ", oEx);
		}

		return false;
	}

	@Override
	public boolean updateAIModel(AIModel oAIModel) {
		if (oAIModel == null || Utils.isNullOrEmpty(oAIModel.getId())) {
			WasdiLog.errorLog("AIModelsRepository.updateAIModel: model and ID are required");
			return false;
		}

		try {
			String sJSON = s_oMapper.writeValueAsString(oAIModel);
			Document oFilter = new Document("id", oAIModel.getId());
			Document oUpdate = new Document("$set", Document.parse(sJSON));
			UpdateResult oResult = getCollection(m_sThisCollection).updateOne(oFilter, oUpdate);
			return oResult.getMatchedCount() == 1;
		} catch (JsonProcessingException | MongoException oEx) {
			WasdiLog.errorLog("AIModelsRepository.updateAIModel: exception ", oEx);
		}

		return false;
	}

	@Override
	public boolean deleteAIModel(String sId) {
		if (Utils.isNullOrEmpty(sId)) {
			WasdiLog.errorLog("AIModelsRepository.deleteAIModel: ID is required");
			return false;
		}

		try {
			DeleteResult oResult = getCollection(m_sThisCollection).deleteOne(new Document("id", sId));
			return oResult.getDeletedCount() == 1;
		} catch (MongoException oEx) {
			WasdiLog.errorLog("AIModelsRepository.deleteAIModel: exception ", oEx);
		}

		return false;
	}

	@Override
	public AIModel getAIModelById(String sId) {
		if (Utils.isNullOrEmpty(sId)) {
			WasdiLog.errorLog("AIModelsRepository.getAIModelById: ID is required");
			return null;
		}

		try {
			Document oDocument = getCollection(m_sThisCollection).find(new Document("id", sId)).first();
			if (oDocument != null) {
				return s_oMapper.readValue(oDocument.toJson(), AIModel.class);
			}
		} catch (JsonProcessingException | MongoException oEx) {
			WasdiLog.errorLog("AIModelsRepository.getAIModelById: exception ", oEx);
			throw new IllegalStateException("Unable to retrieve AI model", oEx);
		}

		return null;
	}

	@Override
	public List<AIModel> getAIModelsByProcessorIds(List<String> asProcessorIds) {
		List<AIModel> aoModels = new ArrayList<>();
		if (asProcessorIds.isEmpty()) {
			return aoModels;
		}

		try {
			FindIterable<Document> oDocuments = getCollection(m_sThisCollection)
					.find(Filters.in("processorId", asProcessorIds));
			fillList(aoModels, oDocuments, AIModel.class);
		} catch (MongoException oEx) {
			WasdiLog.errorLog("AIModelsRepository.getAIModelsByProcessorIds: exception ", oEx);
			throw new IllegalStateException("Unable to retrieve AI models", oEx);
		}

		return aoModels;
	}
}
