package eureka;

import java.io.File;

public class RunDockerOnServer {
	public static void main(String[] args) throws Exception {
		try {
			RemoteCommandExecutor.runWithPpk("10.10.2.180", // host/IP
					"ubuntu", // SSH username
					"C://Users//cpatil//Downloads//set-qa-240524_5.ppk", // path to PPK file
					null, // passphrase or null
					"cd /data/pi-services &&  docker-compose up -d eureka" 
							+ "&&  docker-compose up -d config"
							+ " &&  docker-compose up -d fusion-gateway"
							+ " &&  docker-compose up -d social-comments-model" // command to execute
			);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
//		File f = new File("C://Users//cpatil//Downloads//set-qa-240524_5.ppk");
//	    System.out.println("Exists? " + f.exists());
//	    System.out.println("IsFile? " + f.isFile());
}
//}
