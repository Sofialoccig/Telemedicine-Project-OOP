package patient.network;

import org.junit.jupiter.api.Test;
import patient.model.symptoms.Symptoms;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

//No de las diapositivas: estos tests los hemos diseñado nosotros. El servidor falso usa ServerSocket y Socket como en el tema 4.
class PatientClientProtocolTest {

    private static class FakeServer {

        private final ServerSocket serverSocket;
        private final String response;
        private final BlockingQueue<String> received=new LinkedBlockingQueue<>();

        FakeServer(String response) throws IOException {
            this.serverSocket=new ServerSocket(0);
            this.response=response;
            Thread thread=new Thread(this::serve);
            thread.setDaemon(true);
            thread.start();
        }

        int getPort() {
            return serverSocket.getLocalPort();
        }

        private void serve() {
            try (Socket socket=serverSocket.accept();
                 BufferedReader reader=new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter writer=new PrintWriter(socket.getOutputStream(),true)) {
                String line;
                while ((line=reader.readLine())!=null) {
                    received.add(line);
                    if (response!=null&&!line.startsWith("DISCONNECT")) {
                        writer.println(response);
                    }
                }
            } catch (IOException ex) {
                //El cliente ha cerrado la conexión o el test ha cerrado el servidor
            }
        }

        String nextLine() throws InterruptedException {
            return received.poll(5,TimeUnit.SECONDS);
        }

        void close() throws IOException {
            serverSocket.close();
        }
    }

    private PatientClient connectTo(FakeServer server) throws PatientClientException {
        PatientClient client=new PatientClient();
        client.connect("localhost",server.getPort());
        return client;
    }

    @Test
    void registerSendsProtocolMessageAndReturnsTrueOnOk() throws Exception {
        FakeServer server=new FakeServer("REGISTER_OK");
        PatientClient client=connectTo(server);

        boolean result=client.register("pacienteTest","Clave1");

        assertTrue(result);
        assertEquals("REGISTER|pacienteTest|Clave1",server.nextLine());
        client.disconnect(null);
        server.close();
    }

    @Test
    void registerReturnsFalseOnError() throws Exception {
        FakeServer server=new FakeServer("REGISTER_ERROR");
        PatientClient client=connectTo(server);

        assertFalse(client.register("pacienteTest","Clave1"));

        client.disconnect(null);
        server.close();
    }

    @Test
    void loginSendsProtocolMessageAndReturnsTrueOnOk() throws Exception {
        FakeServer server=new FakeServer("LOGIN_OK");
        PatientClient client=connectTo(server);

        boolean result=client.login("pacienteTest","Clave1");

        assertTrue(result);
        assertEquals("LOGIN|pacienteTest|Clave1",server.nextLine());
        client.disconnect(null);
        server.close();
    }

    @Test
    void loginReturnsFalseOnError() throws Exception {
        FakeServer server=new FakeServer("LOGIN_ERROR");
        PatientClient client=connectTo(server);

        assertFalse(client.login("pacienteTest","claveMala"));

        client.disconnect(null);
        server.close();
    }

    @Test
    void sendSymptomsReturnsTrueOnOk() throws Exception {
        FakeServer server=new FakeServer("SYMPTOMS_OK");
        PatientClient client=connectTo(server);

        boolean result=client.sendSymptoms(new Symptoms(true,false,true,false),"pacienteTest");

        assertTrue(result);
        assertTrue(server.nextLine().startsWith("SYMPTOMS|"));
        client.disconnect(null);
        server.close();
    }

    @Test
    void sendSymptomsWithNullThrowsException() {
        PatientClient client=new PatientClient();

        assertThrows(IllegalArgumentException.class,()->client.sendSymptoms(null,"pacienteTest"));
    }

    @Test
    void disconnectWithUsernameSendsDisconnectWithUsername() throws Exception {
        FakeServer server=new FakeServer(null);
        PatientClient client=connectTo(server);

        client.disconnect("pacienteTest");

        assertEquals("DISCONNECT|pacienteTest",server.nextLine());
        server.close();
    }

    @Test
    void disconnectWithoutUsernameSendsPlainDisconnect() throws Exception {
        FakeServer server=new FakeServer(null);
        PatientClient client=connectTo(server);

        client.disconnect(null);

        assertEquals("DISCONNECT",server.nextLine());
        server.close();
    }

    @Test
    void connectToUnavailableServerThrowsException() throws Exception {
        ServerSocket temporary=new ServerSocket(0);
        int freePort=temporary.getLocalPort();
        temporary.close();
        PatientClient client=new PatientClient();

        assertThrows(PatientClientException.class,()->client.connect("localhost",freePort));
    }

    @Test
    void serverClosingTheConnectionThrowsException() throws Exception {
        ServerSocket serverSocket=new ServerSocket(0);
        Thread closer=new Thread(()->{
            try {
                serverSocket.accept().close();
            } catch (IOException ex) {
                //No hace falta hacer nada
            }
        });
        closer.setDaemon(true);
        closer.start();
        PatientClient client=new PatientClient();
        client.connect("localhost",serverSocket.getLocalPort());

        assertThrows(PatientClientException.class,()->client.login("pacienteTest","Clave1"));

        serverSocket.close();
    }
}