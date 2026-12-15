package wasdi.shared.data.sqlite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import wasdi.shared.business.aimodels.AITrainingProcessor;
import wasdi.shared.business.processors.Processor;
import wasdi.shared.config.WasdiConfig;
import wasdi.shared.data.interfaces.IProcessorRepositoryBackend;
import wasdi.shared.utils.Utils;
import wasdi.shared.utils.log.WasdiLog;

public class SqliteProcessorRepositoryBackend extends SqliteRepository implements IProcessorRepositoryBackend {

	public SqliteProcessorRepositoryBackend() {
		m_sThisCollection = "processors";
		this.ensureTable(m_sThisCollection);
	}

	@Override
	public boolean insertProcessor(Processor oProcessor) {
		try {
			return insert(m_sThisCollection, oProcessor.getProcessorId(), oProcessor);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.insertProcessor :error ", oEx);
		}

		return false;
	}

	@Override
	public Processor getProcessor(String sProcessorId) {
		try {
			return findOneWhere(m_sThisCollection, "processorId", sProcessorId, Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getProcessor :error ", oEx);
		}

		return null;
	}

	@Override
	public Processor getProcessorByName(String sName) {
		if (Utils.isNullOrEmpty(sName)) {
			return null;
		}

		try {
			return findOneWhere(m_sThisCollection, "name", sName, Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getProcessorByName :error ", oEx);
		}

		return null;
	}

	@Override
	public boolean updateProcessor(Processor oProcessor) {
		try {
			return updateWhere(m_sThisCollection, "processorId", oProcessor.getProcessorId(), oProcessor);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.updateProcessor :error ", oEx);
		}

		return false;
	}

	@Override
	public List<Processor> getProcessorByUser(String sUserId) {
		try {
			return findAllWhere(m_sThisCollection, "userId", sUserId, Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getProcessorByUser :error ", oEx);
		}

		return new ArrayList<>();
	}

	@Override
	public List<Processor> getProcessorsByUserAndType(String sUserId, String sType) {
		throw new UnsupportedOperationException("getProcessorsByUserAndType is not supported by SQLite yet");
	}

	@Override
	public List<AITrainingProcessor> getAITrainingProcessors() {
		throw new UnsupportedOperationException("getAITrainingProcessors is not supported by SQLite yet");
	}

	@Override
	public AITrainingProcessor getAITrainingProcessor(String sProcessorId) {
		throw new UnsupportedOperationException("getAITrainingProcessor is not supported by SQLite yet");
	}

	@Override
	public List<Processor> findProcessorsByPartialName(String sPartialName) {
		List<Processor> aoReturnList = new ArrayList<>();

		if (Utils.isNullOrEmpty(sPartialName) || sPartialName.length() < 3) {
			return aoReturnList;
		}

		try {
			String sPattern = "%" + sPartialName + "%";
			String sQuery = "SELECT data FROM " + m_sThisCollection
					+ " WHERE LOWER(json_extract(data,'$.processorId')) LIKE LOWER(?)"
					+ " OR LOWER(json_extract(data,'$.name')) LIKE LOWER(?)"
					+ " OR LOWER(json_extract(data,'$.friendlyName')) LIKE LOWER(?)"
					+ " OR LOWER(json_extract(data,'$.description')) LIKE LOWER(?)"
					+ " ORDER BY json_extract(data,'$.name') ASC";
			return queryList(sQuery, Arrays.asList(sPattern, sPattern, sPattern, sPattern), Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.findProcessorsByPartialName :error ", oEx);
		}

		return aoReturnList;
	}

	@Override
	public int getNextProcessorPort() {
		int iPort = -1;

		try {
			String sQuery = "SELECT data FROM " + m_sThisCollection
					+ " ORDER BY json_extract(data,'$.port') DESC LIMIT 1";
			Processor oProcessor = queryOne(sQuery, Arrays.asList(), Processor.class);
			if (oProcessor != null) {
				iPort = oProcessor.getPort();
			}
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getNextProcessorPort :error ", oEx);
		}

		if (iPort == -1) {
			iPort = WasdiConfig.Current.dockers.processorsInternalPort;
		} else {
			iPort++;
		}

		return iPort;
	}

	@Override
	public boolean deleteProcessor(String sProcessorId) {
		if (Utils.isNullOrEmpty(sProcessorId)) {
			return false;
		}

		try {
			int iDeleteCount = deleteWhere(m_sThisCollection, "processorId", sProcessorId);
			return iDeleteCount == 1;
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.deleteProcessor :error ", oEx);
		}

		return false;
	}

	@Override
	public int deleteProcessorByUser(String sUserId) {
		if (Utils.isNullOrEmpty(sUserId)) {
			return 0;
		}

		try {
			int iCount = (int) countWhere(m_sThisCollection, "userId", sUserId);
			deleteWhere(m_sThisCollection, "userId", sUserId);
			return iCount;
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.deleteProcessorByUser :error ", oEx);
		}

		return 0;
	}

	@Override
	public List<Processor> getDeployedProcessors() {
		return getDeployedProcessors("_id");
	}

	@Override
	public List<Processor> getDeployedProcessors(String sOrderBy) {
		return getDeployedProcessors(sOrderBy, 1);
	}

	@Override
	public List<Processor> getDeployedProcessors(String sOrderBy, int iDirection) {
		try {
			String sDir = (iDirection >= 0) ? "ASC" : "DESC";
			String sSortExpr = "_id".equals(sOrderBy) ? "id" : "json_extract(data,'$." + sOrderBy + "')";
			String sQuery = "SELECT data FROM " + m_sThisCollection + " ORDER BY " + sSortExpr + " " + sDir;
			return queryList(sQuery, Arrays.asList(), Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getDeployedProcessors :error ", oEx);
		}

		return new ArrayList<>();
	}

	@Override
	public List<Processor> getDeployedProcessorsLightweight() {
		try {
			String sQuery = "SELECT json_object('processorId', json_extract(data,'$.processorId'),"
					+ " 'userId', json_extract(data,'$.userId'),"
					+ " 'isPublic', json_extract(data,'$.isPublic'))"
					+ " FROM " + m_sThisCollection + " ORDER BY id ASC";
			return queryList(sQuery, Arrays.asList(), Processor.class);
		}
		catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getDeployedProcessorsLightweight :error ", oEx);
		}

		return new ArrayList<>();
	}

	@Override
	public List<Processor> getMarketplaceProcessors(String sOrderBy, int iDirection) {
		try {
			String sDir = (iDirection >= 0) ? "ASC" : "DESC";
			String sSortExpr = "_id".equals(sOrderBy) ? "id" : "json_extract(data,'$." + sOrderBy + "')";
			String sQuery = "SELECT data FROM " + m_sThisCollection
					+ " WHERE json_extract(data,'$.showInStore') = 1"
					+ " ORDER BY " + sSortExpr + " " + sDir;
			return queryList(sQuery, Arrays.asList(), Processor.class);
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getMarketplaceProcessors :error ", oEx);
		}

		return new ArrayList<>();
	}

	@Override
	public List<Processor> getMarketplaceProcessorsPage(
			String sUserId,
			List<String> asSharedProcessorIds,
			String sName,
			List<String> asCategories,
			List<String> asPublishers,
			float fMaxPrice,
			String sOrderBy,
			int iDirection,
			int iPage,
			int iItemsPerPage) {
		if (iPage < 0) {
			iPage = 0;
		}
		if (iItemsPerPage <= 0) {
			iItemsPerPage = 12;
		}

		try {
			List<Object> aoParams = new ArrayList<>();
			StringBuilder oWhere = new StringBuilder();
			oWhere.append(" WHERE json_extract(data,'$.showInStore') = 1");

			List<String> asAccessClauses = new ArrayList<>();
			asAccessClauses.add("json_extract(data,'$.isPublic') = 1");
			if (!Utils.isNullOrEmpty(sUserId)) {
				asAccessClauses.add("json_extract(data,'$.userId') = ?");
				aoParams.add(sUserId);
			}
			if (asSharedProcessorIds != null && !asSharedProcessorIds.isEmpty()) {
				asAccessClauses.add("json_extract(data,'$.processorId') IN (" + getPlaceholders(asSharedProcessorIds.size()) + ")");
				aoParams.addAll(asSharedProcessorIds);
			}
			oWhere.append(" AND (").append(String.join(" OR ", asAccessClauses)).append(")");

			if (!Utils.isNullOrEmpty(sName)) {
				String sLike = "%" + sName + "%";
				oWhere.append(" AND (")
						.append("LOWER(json_extract(data,'$.name')) LIKE LOWER(?)")
						.append(" OR LOWER(json_extract(data,'$.friendlyName')) LIKE LOWER(?)")
						.append(")");
				aoParams.add(sLike);
				aoParams.add(sLike);
			}

			if (asCategories != null && !asCategories.isEmpty()) {
				oWhere.append(" AND EXISTS (")
						.append("SELECT 1 FROM json_each(json_extract(data,'$.categories')) c ")
						.append("WHERE c.value IN (")
						.append(getPlaceholders(asCategories.size()))
						.append(")")
						.append(")");
				aoParams.addAll(asCategories);
			}

			if (asPublishers != null && !asPublishers.isEmpty()) {
				oWhere.append(" AND json_extract(data,'$.userId') IN (")
						.append(getPlaceholders(asPublishers.size()))
						.append(")");
				aoParams.addAll(asPublishers);
			}

			if (fMaxPrice >= 0) {
				oWhere.append(" AND json_extract(data,'$.ondemandPrice') <= ?");
				aoParams.add(fMaxPrice);
			}

			String sDir = (iDirection >= 0) ? "ASC" : "DESC";
			String sSortExpr = getSqliteSortExpr(sOrderBy);
			String sQuery = "SELECT data FROM " + m_sThisCollection
					+ oWhere
					+ " ORDER BY " + sSortExpr + " " + sDir
					+ " LIMIT ? OFFSET ?";

			aoParams.add(iItemsPerPage);
			aoParams.add(iPage * iItemsPerPage);

			return queryList(sQuery, aoParams, Processor.class);
		}
		catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.getMarketplaceProcessorsPage :error ", oEx);
		}

		return new ArrayList<>();
	}

	private String getSqliteSortExpr(String sOrderBy) {
		if (Utils.isNullOrEmpty(sOrderBy) || "_id".equals(sOrderBy)) {
			return "id";
		}

		switch (sOrderBy) {
			case "friendlyName":
			case "updateDate":
			case "ondemandPrice":
			case "name":
				return "json_extract(data,'$." + sOrderBy + "')";
			default:
				return "json_extract(data,'$.friendlyName')";
		}
	}

	private String getPlaceholders(int iCount) {
		if (iCount <= 0) {
			return "";
		}

		StringBuilder oSb = new StringBuilder();
		for (int i = 0; i < iCount; i++) {
			if (i > 0) {
				oSb.append(",");
			}
			oSb.append("?");
		}
		return oSb.toString();
	}

	@Override
	public long countProcessors() {
		return count(m_sThisCollection);
	}

	@Override
	public long countProcessors(boolean bPublicOnly) {
		return countProcessors(false, bPublicOnly);
	}

	@Override
	public long countProcessors(boolean bInAppStoreOnly, boolean bPublicOnly) {
		try {
			if (!bPublicOnly && !bInAppStoreOnly) {
				return count(m_sThisCollection);
			}

			StringBuilder oSb = new StringBuilder("SELECT COUNT(*) FROM " + m_sThisCollection + " WHERE 1=1");
			List<Object> aoParams = new ArrayList<>();

			if (bPublicOnly) {
				oSb.append(" AND json_extract(data,'$.isPublic') = 1");
			}
			if (bInAppStoreOnly) {
				oSb.append(" AND json_extract(data,'$.showInStore') = 1");
			}

			String sResult = queryOne(oSb.toString(), aoParams, String.class);
			return sResult != null ? Long.parseLong(sResult) : -1L;
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.countProcessors( " + bInAppStoreOnly + ", " + bPublicOnly + " ): ", oEx);
		}
		return -1L;
	}

	@Override
	public boolean deleteProcessorByName(String sProcessorName) {
		if (Utils.isNullOrEmpty(sProcessorName)) {
			return false;
		}

		try {
			int iDeleteCount = deleteWhere(m_sThisCollection, "name", sProcessorName);
			return iDeleteCount == 1;
		} catch (Exception oEx) {
			WasdiLog.errorLog("ProcessorRepository.deleteProcessorByName :error ", oEx);
		}

		return false;
	}
}
