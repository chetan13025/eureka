package eureka;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

//import com.jcraft.jsch.ChannelExec;
//import com.jcraft.jsch.JSch;
//import com.jcraft.jsch.Session;

import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import net.schmizz.sshj.userauth.keyprovider.PuTTYKeyFile;

public class RemoteCommandExecutor {
	/*
	* @param host       remote host (IP/hostname)
     * @param user       ssh username
     * @param ppkPath    path to .ppk file
     * @param passphrase passphrase for .ppk or null if none
     * @param command    command to execute
     * @throws Exception on failure
     */
	public static void runWithPpk(String host, String user, String ppkPath, String passphrase, String command) throws Exception {
	    File ppkFile = new File(ppkPath);
	    if (!ppkFile.exists() || !ppkFile.isFile()) {
	        throw new IllegalArgumentException("PPK file not found: " + ppkPath);
	    }

	    SSHClient ssh = new SSHClient();
	    ssh.addHostKeyVerifier(new PromiscuousVerifier());

	    try {
	        ssh.connect(host);

	        // Use correct overload depending on whether passphrase is provided
	        KeyProvider keyProvider;
	        if (passphrase == null || passphrase.isEmpty()) {
	            keyProvider = ssh.loadKeys(ppkPath);      // for unencrypted keys
	        } else {
	            keyProvider = ssh.loadKeys(ppkPath, passphrase); // for encrypted keys
	        }

	        // Authenticate using the key provider
	        ssh.authPublickey(user, keyProvider);

	        try (net.schmizz.sshj.connection.channel.direct.Session session = ssh.startSession()) {
	            net.schmizz.sshj.connection.channel.direct.Session.Command cmd = session.exec(command);

	            StreamCollector stdoutCollector = new StreamCollector(cmd.getInputStream());
	            StreamCollector stderrCollector = new StreamCollector(cmd.getErrorStream());
	            Thread tOut = new Thread(stdoutCollector, "stdout-reader");
	            Thread tErr = new Thread(stderrCollector, "stderr-reader");
	            tOut.start();
	            tErr.start();

	            cmd.join(10, TimeUnit.MINUTES);
	            tOut.join(2000);
	            tErr.join(2000);

	            Integer exitStatus = cmd.getExitStatus();
	            System.out.println("---- Command finished ----");
	            System.out.println("Exit status: " + exitStatus);
	            System.out.println("STDOUT:\n" + stdoutCollector.getCollected());
	            System.out.println("STDERR:\n" + stderrCollector.getCollected());
	        }
	    } finally {
	        try { ssh.disconnect(); } catch (IOException ignored) {}
	        try { ssh.close(); } catch (IOException ignored) {}
	    }
	}
	private static class StreamCollector implements Runnable {

	    private final InputStream in;
	    private final StringBuilder out = new StringBuilder();

	    StreamCollector(InputStream in) {
	        this.in = in;
	    }

	    @Override
	    public void run() {
	        try (BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
	            String line;
	            while ((line = br.readLine()) != null) {
	                out.append(line).append(System.lineSeparator());
	            }
	        } catch (IOException e) {
	            out.append("[ERROR reading stream] ").append(e.getMessage())
	               .append(System.lineSeparator());
	        }
	    }

	    public String getCollected() {
	        return out.toString();
	    }
	}
}