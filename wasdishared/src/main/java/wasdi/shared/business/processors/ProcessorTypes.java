package wasdi.shared.business.processors;

/**
 * Processor Type static definition
 * @author p.campanella
 *
 */
public class ProcessorTypes {
	
	private ProcessorTypes() {
		// private constructor to hide the public implicit one 
	}
	
	public static String UBUNTU_PYTHON37_SNAP = "ubuntu_python37_snap";
	public static String IDL = "ubuntu_idl372";
	public static String OCTAVE = "octave";
	public static String CONDA = "conda";
	public static String JUPYTER_NOTEBOOK = "jupyter-notebook";
	public static String CSHARP = "csharp";
	public static String EOEPCA = "eoepca";
	public static String OGC_APP_PACKAGE = "ogc_app_package";
	public static String PYTHON_PIP_2 = "python_pip_2";
	public static String PIP_ONESHOT = "pip_oneshot";
	public static String PYTHON_PIP_2_UBUNTU_20 = "python_pip_2_ubuntu_20";
	public static String JAVA_17_UBUNTU_22 = "java_17_Ubuntu_22";
	public static String PERSONALIZED_DOCKER = "personalized_docker";
	public static String PYTHON312_UBUNTU24 = "python312";
	public static String LOCAL_PYTHON312 = "local_python312";
	public static String GPU_TRAINING_PYTORCH = "gpu_training_pytorch";

	/**
	 * Detect if a processor support the source code from GIT
	 * 
	 * @param sProcessorType processor runtime type
	 * @return true when the processor type uses the centralized Docker build workflow
	 */
	public static boolean supportsGitSource(String sProcessorType) {
		return IDL.equals(sProcessorType)
				|| OCTAVE.equals(sProcessorType)
				|| CONDA.equals(sProcessorType)
				|| CSHARP.equals(sProcessorType)
				|| PYTHON_PIP_2.equals(sProcessorType)
				|| PIP_ONESHOT.equals(sProcessorType)
				|| PYTHON_PIP_2_UBUNTU_20.equals(sProcessorType)
				|| JAVA_17_UBUNTU_22.equals(sProcessorType)
				|| PERSONALIZED_DOCKER.equals(sProcessorType)
				|| PYTHON312_UBUNTU24.equals(sProcessorType)
				|| GPU_TRAINING_PYTORCH.equals(sProcessorType);
	}
	
	
	/**
	 * Obtains the name of the subfolder where the docker template is stored.
	 * @param sProcessorType Processor Type
	 * @return Folder Name (that has to be concatenated to the base processors path)
	 */
	public static String getTemplateFolder(String sProcessorType) {
		if (sProcessorType.equals(IDL)) return "idl";
		else if (sProcessorType.equals(UBUNTU_PYTHON37_SNAP)) return "python37";
		else if (sProcessorType.equals(OCTAVE)) return "octave";
		else if (sProcessorType.equals(CONDA)) return "conda";
		else if (sProcessorType.equals(JUPYTER_NOTEBOOK)) return "jupyter-notebook";
		else if (sProcessorType.equals(CSHARP)) return "csharp";
		else if (sProcessorType.equals(EOEPCA)) return "eoepca";
		else if (sProcessorType.equals(OGC_APP_PACKAGE)) return "ogcAppPackage";
		else if (sProcessorType.equals(PYTHON_PIP_2)) return "python_pip_2";
		else if (sProcessorType.equals(PIP_ONESHOT)) return "pip_oneshot";
		else if (sProcessorType.equals(PYTHON_PIP_2_UBUNTU_20)) return "wasdiUbuntuFocalPython";
		else if (sProcessorType.equals(JAVA_17_UBUNTU_22)) return "java17";
		else if (sProcessorType.equals(PERSONALIZED_DOCKER)) return "personalized_docker";
		else if (sProcessorType.equals(PYTHON312_UBUNTU24)) return "python312";
		else if (sProcessorType.equals(LOCAL_PYTHON312)) return "local_python312";
		else if (sProcessorType.equals(GPU_TRAINING_PYTORCH)) return "gpu_training_pytorch";
		return "";
	}
	
	/**
	 * Detect if a processor Type supports Gpu Inference Execution on third party cloud
	 * 
	 * @param sProcessorType Processor Type
	 * @return True if can run on ext clouds
	 */
	public static boolean supportsGpuInference(String sProcessorType) {
		return CONDA.equals(sProcessorType)
				|| PIP_ONESHOT.equals(sProcessorType)
				|| PERSONALIZED_DOCKER.equals(sProcessorType)
				|| PYTHON312_UBUNTU24.equals(sProcessorType);		
	}
	
	/**
	 * Detect if a processor Type supports Gpu Inference Execution on third party cloud
	 * 
	 * @param sProcessorType Processor Type
	 * @return True if can run on ext clouds
	 */
	public static boolean supportsGpuTraining(String sProcessorType) {
		return CONDA.equals(sProcessorType)
				|| PIP_ONESHOT.equals(sProcessorType)
				|| PERSONALIZED_DOCKER.equals(sProcessorType)
				|| PYTHON312_UBUNTU24.equals(sProcessorType)
				|| GPU_TRAINING_PYTORCH.equals(sProcessorType);		
	}	
	
}
