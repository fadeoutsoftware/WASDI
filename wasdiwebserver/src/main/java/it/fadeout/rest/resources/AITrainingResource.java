package it.fadeout.rest.resources;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.core.StreamingOutput;
import javax.ws.rs.core.UriInfo;

import org.glassfish.jersey.media.multipart.FormDataBodyPart;
import org.glassfish.jersey.media.multipart.FormDataParam;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.swagger.v3.oas.annotations.Operation;
import it.fadeout.Wasdi;
import wasdi.shared.LauncherOperations;
import wasdi.shared.business.Node;
import wasdi.shared.business.Workspace;
import wasdi.shared.business.aimodels.AIModel;
import wasdi.shared.business.aimodels.AITrainingProcessor;
import wasdi.shared.business.aimodels.ProcessorParam;
import wasdi.shared.business.processors.Processor;
import wasdi.shared.business.processors.ProcessorSourceTypes;
import wasdi.shared.business.processors.ProcessorTypes;
import wasdi.shared.business.users.User;
import wasdi.shared.business.users.UserResourcePermission;
import wasdi.shared.config.PathsConfig;
import wasdi.shared.data.AIModelsRepository;
import wasdi.shared.data.ProcessorRepository;
import wasdi.shared.data.UserResourcePermissionRepository;
import wasdi.shared.data.WorkspaceRepository;
import wasdi.shared.data.mongo.MongoRepository;
import wasdi.shared.parameters.AIModelProcessorParameter;
import wasdi.shared.parameters.ProcessorParameter;
import wasdi.shared.utils.PermissionsUtils;
import wasdi.shared.utils.Utils;
import wasdi.shared.utils.log.WasdiLog;
import wasdi.shared.viewmodels.ErrorResponse;
import wasdi.shared.viewmodels.PrimitiveResult;
import wasdi.shared.viewmodels.aimodels.AIModelViewModel;
import wasdi.shared.viewmodels.aimodels.AIProjectViewModel;
import wasdi.shared.viewmodels.processworkspace.RunningProcessorViewModel;

@Path("/aitraining")
public class AITrainingResource {

	@GET
	@Path("/projects/{processorId}/processes")
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Get AI training history", description = "Returns process history for the authenticated user and the specified AI training processor, including active compute nodes when called on the main node.")
	public Response getProjectProcesses(@Context ContainerRequestContext oRequestContext,
			@PathParam("processorId") String sProcessorId) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		String sSessionId = (String) oRequestContext.getProperty("session-id");
		if (oUser == null || Utils.isNullOrEmpty(sSessionId)) {
			WasdiLog.warnLog("AITrainingResource.getProjectProcesses: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		if (Utils.isNullOrEmpty(sProcessorId)) {
			WasdiLog.warnLog("AITrainingResource.getProjectProcesses: processor ID is required");
			return Response.status(Status.BAD_REQUEST).build();
		}

		try {
			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			AITrainingProcessor oProcessor = oProcessorRepository.getAITrainingProcessor(sProcessorId);
			if (oProcessor == null) {
				return Response.status(Status.NOT_FOUND).build();
			}
			if (!PermissionsUtils.canUserAccessProcessor(oUser.getUserId(), oProcessor)) {
				WasdiLog.warnLog("AITrainingResource.getProjectProcesses: processor is not accessible");
				return Response.status(Status.FORBIDDEN).build();
			}

			ProcessWorkspaceResource oProcessResource = new ProcessWorkspaceResource();
			return Response.ok(oProcessResource.getProcessByApplication(oRequestContext, oProcessor.getName())).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.getProjectProcesses: exception ", oEx);
			return Response.serverError().build();
		}
	}

	@POST
	@Path("/projects/{processorId}/run")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Start AI training", description = "Accepts AIProjectViewModel.params and starts training in the processor's stored linked workspace. Checks processor/workspace access and subscription eligibility, without pricing or credits handling. Returns RunningProcessorViewModel.")
	public Response runProject(@Context ContainerRequestContext oRequestContext,
			@PathParam("processorId") String sProcessorId, AIProjectViewModel oProject) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		String sSessionId = (String) oRequestContext.getProperty("session-id");
		if (oUser == null || Utils.isNullOrEmpty(sSessionId)) {
			WasdiLog.warnLog("AITrainingResource.runProject: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		if (Utils.isNullOrEmpty(sProcessorId) || oProject == null || oProject.getParams() == null
				|| oProject.getParams().contains(null)) {
			WasdiLog.warnLog("AITrainingResource.runProject: invalid training request");
			return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("processorId and project params are required; params cannot contain null entries.")).build();
		}

		try {
			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			AITrainingProcessor oProcessor = oProcessorRepository.getAITrainingProcessor(sProcessorId);
			if (oProcessor == null) {
				return Response.status(Status.NOT_FOUND).build();
			}
			if (!PermissionsUtils.canUserAccessProcessor(oUser.getUserId(), oProcessor)) {
				WasdiLog.warnLog("AITrainingResource.runProject: processor is not accessible");
				return Response.status(Status.FORBIDDEN).build();
			}

			String sWorkspaceId = oProcessor.getLinkedWorkspaceId();
			if (Utils.isNullOrEmpty(sWorkspaceId)) {
				WasdiLog.warnLog("AITrainingResource.runProject: project has no linked workspace");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Project has no linked workspace.")).build();
			}
			if (!PermissionsUtils.canUserAccessWorkspace(oUser.getUserId(), sWorkspaceId)) {
				WasdiLog.warnLog("AITrainingResource.runProject: linked workspace is not accessible");
				return Response.status(Status.FORBIDDEN).build();
			}
			PrimitiveResult oSubscriptionResult = PermissionsUtils.userHasValidSubscription(oUser);
			if (!oSubscriptionResult.getBoolValue()) {
				WasdiLog.warnLog("AITrainingResource.runProject: subscription eligibility check failed");
				return Response.status(Status.FORBIDDEN).entity(new ErrorResponse(oSubscriptionResult.getStringValue())).build();
			}

			AIModelProcessorParameter oParameter = new AIModelProcessorParameter();
			oParameter.setParams(oProject.toProcessor().getParams());
			ObjectNode oJsonParams = MongoRepository.s_oMapper.createObjectNode();
			Set<String> asParamNames = new HashSet<>();
			for (ProcessorParam oParam : oParameter.getParams()) {
				if (Utils.isNullOrEmpty(oParam.getName()) || oParam.getName().trim().isEmpty()
						|| Utils.isNullOrEmpty(oParam.getType()) || oParam.getType().trim().isEmpty()
						|| !asParamNames.add(oParam.getName())) {
					WasdiLog.warnLog("AITrainingResource.runProject: parameters require unique names and a type");
					return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Each parameter requires a unique name and a type.")).build();
				}
				oJsonParams.set(oParam.getName(), MongoRepository.s_oMapper.valueToTree(oParam.getValue()));
			}

			// Preserve the JSON input used by existing processor engines alongside typed params.
			oParameter.setJson(URLEncoder.encode(MongoRepository.s_oMapper.writeValueAsString(oJsonParams), StandardCharsets.UTF_8));
			oParameter.setName(oProcessor.getName());
			oParameter.setProcessorID(oProcessor.getProcessorId());
			oParameter.setProcessorType(oProcessor.getType());
			oParameter.setWorkspace(sWorkspaceId);
			oParameter.setWorkspaceOwnerId(Wasdi.getWorkspaceOwner(sWorkspaceId));
			oParameter.setExchange(sWorkspaceId);
			oParameter.setUserId(oUser.getUserId());
			oParameter.setSessionID(sSessionId);
			oParameter.setProcessObjId(Utils.getRandomName());

			PrimitiveResult oResult = Wasdi.runProcess(oUser.getUserId(), sSessionId,
					oParameter.getLauncherOperation(), oProcessor.getName(), oParameter);
			if (!oResult.getBoolValue() || Utils.isNullOrEmpty(oResult.getStringValue())) {
				WasdiLog.errorLog("AITrainingResource.runProject: unable to schedule training");
				int iStatus = oResult.getIntValue();
				if (iStatus < 400 || iStatus > 599) {
					iStatus = 500;
				}
				return Response.status(iStatus).entity(new ErrorResponse("Unable to schedule training.")).build();
			}

			RunningProcessorViewModel oRunning = new RunningProcessorViewModel();
			oRunning.setProcessorId(oProcessor.getProcessorId());
			oRunning.setName(oProcessor.getName());
			oRunning.setProcessingIdentifier(oResult.getStringValue());
			oRunning.setStatus("CREATED");
			oRunning.setJsonEncodedResult("");
			return Response.ok(oRunning).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.runProject: exception ", oEx);
			return Response.serverError().entity(new ErrorResponse("Unable to start training.")).build();
		}
	}

	@GET
	@Path("/models/{id}/download")
	@Produces(MediaType.APPLICATION_OCTET_STREAM)
	@Operation(summary = "Download an AI model", description = "Downloads the stored model file by ID. Requires authentication and ownership of the linked processor; query tokens and sharing are not supported yet.")
	public Response downloadModel(@Context ContainerRequestContext oRequestContext, @PathParam("id") String sId) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.downloadModel: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		if (Utils.isNullOrEmpty(sId)) {
			WasdiLog.warnLog("AITrainingResource.downloadModel: model ID is required");
			return Response.status(Status.BAD_REQUEST).build();
		}

		try {
			AIModelsRepository oModelsRepository = new AIModelsRepository();
			AIModel oModel = oModelsRepository.getAIModelById(sId);
			if (oModel == null) {
				return Response.status(Status.NOT_FOUND).build();
			}
			if (Utils.isNullOrEmpty(oModel.getProcessorId())) {
				WasdiLog.warnLog("AITrainingResource.downloadModel: model has no linked processor");
				return Response.status(Status.FORBIDDEN).build();
			}

			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			Processor oProcessor = oProcessorRepository.getProcessor(oModel.getProcessorId());
			if (oProcessor == null || !oUser.getUserId().equals(oProcessor.getUserId())) {
				WasdiLog.warnLog("AITrainingResource.downloadModel: user does not own the linked processor");
				return Response.status(Status.FORBIDDEN).build();
			}
			if (Utils.isNullOrEmpty(oModel.getPath())) {
				WasdiLog.warnLog("AITrainingResource.downloadModel: model has no stored file");
				return Response.status(Status.NOT_FOUND).build();
			}

			java.nio.file.Path oStorageRoot = new File(PathsConfig.getWasdiBasePath(), "aimodels").getCanonicalFile().toPath();
			java.nio.file.Path oModelFolder = new File(PathsConfig.getAiModelPath(oModel.getId())).getCanonicalFile().toPath();
			File oFile = new File(oModel.getPath()).getCanonicalFile();
			java.nio.file.Path oFilePath = oFile.toPath();
			if (!oModelFolder.startsWith(oStorageRoot) || oModelFolder.equals(oStorageRoot)
					|| !oFilePath.startsWith(oModelFolder) || oFilePath.equals(oModelFolder)) {
				WasdiLog.errorLog("AITrainingResource.downloadModel: stored path is outside model storage");
				return Response.status(Status.FORBIDDEN).build();
			}
			if (!oFile.isFile()) {
				WasdiLog.warnLog("AITrainingResource.downloadModel: model file is missing");
				return Response.status(Status.NOT_FOUND).build();
			}
			if (!oFile.canRead()) {
				throw new IOException("Model file is not readable");
			}

			StreamingOutput oStream = oOutputStream -> {
				try {
					Files.copy(oFilePath, oOutputStream);
				} catch (IOException oEx) {
					WasdiLog.errorLog("AITrainingResource.downloadModel: streaming failed ", oEx);
					throw oEx;
				}
			};
			String sFileName = URLEncoder.encode(oFile.getName(), StandardCharsets.UTF_8).replace("+", "%20");
			return Response.ok(oStream, MediaType.APPLICATION_OCTET_STREAM)
					.header("Content-Disposition", "attachment; filename*=UTF-8''" + sFileName)
					.header("Content-Length", Files.size(oFilePath))
					.header("Access-Control-Expose-Headers", "Content-Disposition, Content-Length")
					.header("Cache-Control", "private, no-store")
					.build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.downloadModel: exception ", oEx);
			return Response.serverError().build();
		}
	}

	@POST
	@Path("/models")
	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Create an AI model", description = "Uploads a model file with model JSON metadata. Requires ownership of the linked processor. Returns HTTP 200 with the generated model ID in PrimitiveResult.stringValue.")
	public Response createModel(@FormDataParam("model") String sModelJSON,
			@FormDataParam("file") FormDataBodyPart oFilePart, @Context ContainerRequestContext oRequestContext) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.createModel: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		if (Utils.isNullOrEmpty(sModelJSON) || oFilePart == null) {
			WasdiLog.warnLog("AITrainingResource.createModel: model JSON and file are required");
			return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("The model and file parts are required.")).build();
		}

		File oCreatedFolder = null;
		File oModelFile = null;
		boolean bModelStored = false;
		try {
			AIModelViewModel oViewModel = MongoRepository.s_oMapper.readValue(sModelJSON, AIModelViewModel.class);
			if (oViewModel == null || Utils.isNullOrEmpty(oViewModel.getProcessorId())
					|| Utils.isNullOrEmpty(oViewModel.getName()) || oViewModel.getName().trim().isEmpty()) {
				WasdiLog.warnLog("AITrainingResource.createModel: invalid model metadata");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("processorId and name are required.")).build();
			}

			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			Processor oProcessor = oProcessorRepository.getProcessor(oViewModel.getProcessorId());
			if (oProcessor == null || !oUser.getUserId().equals(oProcessor.getUserId())) {
				WasdiLog.warnLog("AITrainingResource.createModel: user does not own the linked processor");
				return Response.status(Status.FORBIDDEN).build();
			}

			String sFileName = oFilePart.getFormDataContentDisposition() != null
					? oFilePart.getFormDataContentDisposition().getFileName() : null;
			if (Utils.isNullOrEmpty(sFileName) || sFileName.contains("/") || sFileName.contains("\\")
					|| sFileName.contains(":") || sFileName.indexOf('\0') >= 0
					|| ".".equals(sFileName) || "..".equals(sFileName)) {
				WasdiLog.warnLog("AITrainingResource.createModel: invalid upload filename");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("A valid upload filename is required.")).build();
			}

			String sModelId = UUID.randomUUID().toString();
			File oModelFolder = new File(PathsConfig.getAiModelPath(sModelId));
			Files.createDirectories(oModelFolder.toPath().getParent());
			Files.createDirectory(oModelFolder.toPath());
			oCreatedFolder = oModelFolder;
			oModelFile = new File(oCreatedFolder, sFileName);
			try (InputStream oInputStream = oFilePart.getEntityAs(InputStream.class)) {
				if (oInputStream == null) {
					WasdiLog.warnLog("AITrainingResource.createModel: uploaded file has no content");
					return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("The model file is required.")).build();
				}
				Files.copy(oInputStream, oModelFile.toPath());
			}
			if (Files.size(oModelFile.toPath()) == 0) {
				WasdiLog.warnLog("AITrainingResource.createModel: uploaded file is empty");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("The model file is empty.")).build();
			}

			AIModel oModel = oViewModel.toModel();
			oModel.setId(sModelId);
			oModel.setName(oModel.getName().trim());
			oModel.setPath(oModelFile.getAbsolutePath());
			oModel.setLastUpdated(System.currentTimeMillis());
			AIModelsRepository oModelsRepository = new AIModelsRepository();
			if (!oModelsRepository.insertAIModel(oModel)) {
				throw new IllegalStateException("Unable to store AI model");
			}
			bModelStored = true;

			PrimitiveResult oResult = new PrimitiveResult();
			oResult.setBoolValue(true);
			oResult.setIntValue(200);
			oResult.setStringValue(sModelId);
			return Response.ok(oResult).build();
		} catch (JsonProcessingException oEx) {
			WasdiLog.warnLog("AITrainingResource.createModel: invalid model JSON - " + oEx.getMessage());
			return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Invalid model JSON.")).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.createModel: exception ", oEx);
			return Response.serverError().entity(new ErrorResponse("Unable to create AI model.")).build();
		} finally {
			if (!bModelStored && oCreatedFolder != null) {
				try {
					if (oModelFile != null) {
						Files.deleteIfExists(oModelFile.toPath());
					}
					Files.deleteIfExists(oCreatedFolder.toPath());
				} catch (IOException oEx) {
					WasdiLog.errorLog("AITrainingResource.createModel: unable to clean up failed upload ", oEx);
				}
			}
		}
	}

	@GET
	@Path("/models/{id}")
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Get an AI model", description = "Get a registered model by ID, restricted to the owner of its linked processor. Sharing is not supported yet.")
	public Response getModel(@Context ContainerRequestContext oRequestContext, @PathParam("id") String sId) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.getModel: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		if (Utils.isNullOrEmpty(sId)) {
			WasdiLog.warnLog("AITrainingResource.getModel: model ID is required");
			return Response.status(Status.BAD_REQUEST).build();
		}

		try {
			AIModelsRepository oModelsRepository = new AIModelsRepository();
			AIModel oModel = oModelsRepository.getAIModelById(sId);
			if (oModel == null) {
				return Response.status(Status.NOT_FOUND).build();
			}
			if (Utils.isNullOrEmpty(oModel.getProcessorId())) {
				WasdiLog.warnLog("AITrainingResource.getModel: model has no linked processor");
				return Response.status(Status.FORBIDDEN).build();
			}

			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			Processor oProcessor = oProcessorRepository.getProcessor(oModel.getProcessorId());
			if (oProcessor == null || !oUser.getUserId().equals(oProcessor.getUserId())) {
				WasdiLog.warnLog("AITrainingResource.getModel: user does not own the linked processor");
				return Response.status(Status.FORBIDDEN).build();
			}
			return Response.ok(new AIModelViewModel(oModel)).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.getModel: exception ", oEx);
			return Response.serverError().build();
		}
	}

	@GET
	@Path("/models")
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Get registered AI models", description = "Get models linked to processors owned by the logged-in user. Shared and public external models are not included yet.")
	public Response getModels(@Context ContainerRequestContext oRequestContext) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.getModels: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}

		try {
			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			List<Processor> aoProcessors = oProcessorRepository.getProcessorByUser(oUser.getUserId());
			List<String> asProcessorIds = new ArrayList<>();
			for (Processor oProcessor : aoProcessors) {
				asProcessorIds.add(oProcessor.getProcessorId());
			}

			AIModelsRepository oModelsRepository = new AIModelsRepository();
			List<AIModel> aoModels = oModelsRepository.getAIModelsByProcessorIds(asProcessorIds);
			List<AIModelViewModel> aoViewModels = new ArrayList<>();
			for (AIModel oModel : aoModels) {
				aoViewModels.add(new AIModelViewModel(oModel));
			}
			return Response.ok(aoViewModels).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.getModels: exception ", oEx);
			return Response.serverError().build();
		}
	}

	@POST
	@Path("/projects")
	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Create an AI project", description = "Accepts project JSON and a ZIP file for UPLOAD, or project JSON with a Git URL for GIT. Creates a private project and schedules deployment.")
	public Response createProject(@FormDataParam("project") String sProjectJSON, @FormDataParam("file") FormDataBodyPart oFilePart, @Context ContainerRequestContext oRequestContext, @Context UriInfo oUriInfo) {
		
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		String sSessionId = (String) oRequestContext.getProperty("session-id");
		
		if (oUser == null || Utils.isNullOrEmpty(sSessionId)) {
			WasdiLog.warnLog("AITrainingResource.createProject: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		
		if (Utils.isNullOrEmpty(sProjectJSON)) {
			WasdiLog.warnLog("AITrainingResource.createProject: project JSON is required");
			return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("The project part is required.")).build();
		}

		File oCreatedFolder = null;
		File oZipFile = null;
		boolean bProcessorStored = false;
		URI oProjectUri = null;
		
		try {
			AIProjectViewModel oProject = MongoRepository.s_oMapper.readValue(sProjectJSON, AIProjectViewModel.class);
			if (oProject == null || Utils.isNullOrEmpty(oProject.getName())
					|| Utils.isNullOrEmpty(oProject.getWorkspaceId()) || Utils.isNullOrEmpty(oProject.getSourceType())
					|| (oProject.getParams() != null && oProject.getParams().contains(null))) {
				WasdiLog.warnLog("AITrainingResource.createProject: invalid project data");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Name, workspaceId and sourceType are required; params cannot contain null entries.")).build();
			}

			String sName = oProject.getName().trim().toLowerCase(Locale.ROOT);
			if (sName.isEmpty() || sName.contains("/") || sName.contains("\\") || sName.contains("#")
					|| sName.matches(".*\\s.*") || ".".equals(sName) || "..".equals(sName)) {
				WasdiLog.warnLog("AITrainingResource.createProject: invalid processor name");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Invalid processor name.")).build();
			}
			oProject.setName(sName);
			oProject.setSourceType(oProject.getSourceType().trim().toUpperCase(Locale.ROOT));
			boolean bUpload = ProcessorSourceTypes.UPLOAD.equals(oProject.getSourceType());
			boolean bGit = ProcessorSourceTypes.GIT.equals(oProject.getSourceType());
			if ((!bUpload && !bGit)
					|| (bUpload && (oFilePart == null || !Utils.isNullOrEmpty(oProject.getGitRepositoryUrl())))
					|| (bGit && (oFilePart != null || !ProcessorsResource.isValidPublicGitRepositoryUrl(oProject.getGitRepositoryUrl())))) {
				WasdiLog.warnLog("AITrainingResource.createProject: invalid project source");
				return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Use UPLOAD with a ZIP file, or GIT with a public HTTPS Git URL, not both.")).build();
			}
			if (bGit) {
				oProject.setGitRepositoryUrl(oProject.getGitRepositoryUrl().trim());
			}

			if (!PermissionsUtils.canUserAccessWorkspace(oUser.getUserId(), oProject.getWorkspaceId())) {
				WasdiLog.warnLog("AITrainingResource.createProject: workspace is not accessible");
				return Response.status(Status.FORBIDDEN).entity(new ErrorResponse("Workspace is not accessible.")).build();
			}

			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			if (oProcessorRepository.getProcessorByName(sName) != null) {
				WasdiLog.warnLog("AITrainingResource.createProject: processor name already exists");
				return Response.status(Status.CONFLICT).entity(new ErrorResponse("Processor name already exists.")).build();
			}
			WorkspaceRepository oWorkspaceRepository = new WorkspaceRepository();
			Workspace oDeployWorkspace = oWorkspaceRepository.getByNameAndNode(Wasdi.s_sLocalWorkspaceName, "wasdi");
			Node oNode = Wasdi.getActualNode();
			if (oDeployWorkspace == null || oNode == null) {
				throw new IllegalStateException("Deployment workspace or node is not configured");
			}

			String sProcessorId = UUID.randomUUID().toString();
			oProjectUri = oUriInfo.getAbsolutePathBuilder().path(sProcessorId).build();
			AITrainingProcessor oProcessor = oProject.toProcessor();
			oProcessor.setProcessorId(sProcessorId);
			oProcessor.setUserId(oUser.getUserId());
			oProcessor.setFriendlyName(sName);
			oProcessor.setType(ProcessorTypes.GPU_TRAINING_PYTORCH);
			oProcessor.setVersion("1");
			oProcessor.setPort(-1);
			oProcessor.setIsPublic(0);
			oProcessor.getHwRequirements().setGpuTraining(true);
			oProcessor.setNodeCode(oNode.getNodeCode());
			oProcessor.setNodeUrl(oNode.getNodeBaseAddress());
			Date oDate = new Date();
			oProcessor.setUploadDate((double) oDate.getTime());
			oProcessor.setUpdateDate((double) oDate.getTime());
			oProcessor.setNoLogoPlaceholderIndex(Utils.getRandomNumber(1, 8));

			File oProcessorFolder = new File(PathsConfig.getProcessorFolder(sName));
			Files.createDirectories(oProcessorFolder.toPath().getParent());
			Files.createDirectory(oProcessorFolder.toPath());
			oCreatedFolder = oProcessorFolder;
			if (bUpload) {
				oZipFile = new File(oCreatedFolder, sProcessorId + ".zip");
				try (InputStream oInputStream = oFilePart.getEntityAs(InputStream.class)) {
					Files.copy(oInputStream, oZipFile.toPath());
				}
				try (ZipFile oArchive = new ZipFile(oZipFile)) {
					if (oArchive.size() == 0) {
						throw new ZipException("The ZIP file is empty");
					}
				}
			}

			if (!oProcessorRepository.insertProcessor(oProcessor)) {
				throw new IllegalStateException("Unable to store AI training processor");
			}
			bProcessorStored = true;

			ProcessorParameter oDeployParameter = new ProcessorParameter();
			oDeployParameter.setName(sName);
			oDeployParameter.setProcessorID(sProcessorId);
			oDeployParameter.setWorkspace(oDeployWorkspace.getWorkspaceId());
			oDeployParameter.setUserId(oUser.getUserId());
			oDeployParameter.setExchange(oProject.getWorkspaceId());
			oDeployParameter.setProcessObjId(Utils.getRandomName());
			oDeployParameter.setProcessorType(oProcessor.getType());
			oDeployParameter.setWorkspaceOwnerId(Wasdi.getWorkspaceOwner(oProject.getWorkspaceId()));
			PrimitiveResult oResult = Wasdi.runProcess(oUser.getUserId(), sSessionId,LauncherOperations.DEPLOYPROCESSOR.name(), sName, oDeployParameter);
			
			if (!oResult.getBoolValue()) {
				throw new IllegalStateException("Unable to schedule AI project deployment");
			}
			
			return Response.created(oProjectUri).entity(AIProjectViewModel.fromProcessor(oProcessor)).build();
			
		} 
		catch (JsonProcessingException | ZipException oEx) {
			WasdiLog.warnLog("AITrainingResource.createProject: invalid JSON or ZIP file - " + oEx.getMessage());
			return Response.status(Status.BAD_REQUEST).entity(new ErrorResponse("Invalid project JSON or ZIP file.")).build();
		} 
		catch (FileAlreadyExistsException oEx) {
			WasdiLog.warnLog("AITrainingResource.createProject: processor folder already exists");
			return Response.status(Status.CONFLICT).entity(new ErrorResponse("Processor folder already exists.")).build();
		} 
		catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.createProject: exception ", oEx);
			
			if (bProcessorStored) {
				
				return Response.serverError().location(oProjectUri).entity(new ErrorResponse("Project was saved, but deployment could not be scheduled.")).build();
			}
			return Response.serverError().entity(new ErrorResponse("Unable to create AI project.")).build();
		} 
		finally {
			if (!bProcessorStored && oCreatedFolder != null) {
				try {
					if (oZipFile != null) {
						Files.deleteIfExists(oZipFile.toPath());
					}
					Files.deleteIfExists(oCreatedFolder.toPath());
				} catch (IOException oEx) {
					WasdiLog.errorLog("AITrainingResource.createProject: unable to clean up failed upload ", oEx);
				}
			}
		}
	}

	@GET
	@Path("/projects/{processorId}")
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Get a single AI project", description = "Get an owned, shared or public AI project by processor ID")
	public Response getProject(@Context ContainerRequestContext oRequestContext, @PathParam("processorId") String sProcessorId) {
		User oUser = (User) oRequestContext.getProperty("authenticated-user");
		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.getProject: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}

		if (Utils.isNullOrEmpty(sProcessorId)) {
			WasdiLog.warnLog("AITrainingResource.getProject: processor ID is required");
			return Response.status(Status.BAD_REQUEST).build();
		}

		try {
			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			AITrainingProcessor oProcessor = oProcessorRepository.getAITrainingProcessor(sProcessorId);
			if (oProcessor == null) {
				return Response.status(Status.NOT_FOUND).build();
			}

			if (!PermissionsUtils.canUserAccessProcessor(oUser.getUserId(), oProcessor)) {
				WasdiLog.warnLog("AITrainingResource.getProject: user cannot access the processor");
				return Response.status(Status.FORBIDDEN).build();
			}

			return Response.ok(AIProjectViewModel.fromProcessor(oProcessor)).build();
		} catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.getProject: exception ", oEx);
			return Response.serverError().build();
		}
	}
	
	@GET
	@Path("/projects")
	@Produces({"application/json", "application/xml", "text/xml" })
	@Operation(summary = "Get the list of AI Projects of the logged user", description = "Get the list of owned, shared and public AI projects without duplicates")
	public Response getProjects(@Context ContainerRequestContext oRequestContext) {
		
		WasdiLog.debugLog("AITrainingResource.getProjects");
		
		// Session checking
		User oUser = (User) oRequestContext.getProperty("authenticated-user");

		if (oUser == null) {
			WasdiLog.warnLog("AITrainingResource.getProjects: invalid session");
			return Response.status(Status.UNAUTHORIZED).build();
		}
		
		try {
			List<AIProjectViewModel> aoReturnList = new ArrayList<>();
			
			ProcessorRepository oProcessorRepository = new ProcessorRepository();
			List<AITrainingProcessor> aoGpuProcessors = oProcessorRepository.getAITrainingProcessors();
			UserResourcePermissionRepository oPermissionRepository = new UserResourcePermissionRepository();
			
			List<UserResourcePermission> aoSharedApplications = oPermissionRepository.getProcessorSharingsByUserId(oUser.getUserId());
			Set<String> asAddedProcessorIds = new HashSet<>();
			
			for (AITrainingProcessor oAITrainingProcessor : aoGpuProcessors) {
				if (!ProcessorTypes.GPU_TRAINING_PYTORCH.equals(oAITrainingProcessor.getType())
						|| !PermissionsUtils.canUserAccessProcessor(oUser.getUserId(), oAITrainingProcessor, aoSharedApplications)
						|| !asAddedProcessorIds.add(oAITrainingProcessor.getProcessorId())) {
					continue;
				}
				
				AIProjectViewModel oVm = AIProjectViewModel.fromProcessor(oAITrainingProcessor);
				aoReturnList.add(oVm);
			}
			
			
			return Response.ok(aoReturnList).build();			
		}
		catch (Exception oEx) {
			WasdiLog.errorLog("AITrainingResource.getProjects: exception ", oEx);
			return Response.serverError().build();
		}
		
		
	}

}
