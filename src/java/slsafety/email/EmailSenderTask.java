package slsafety.email;
import java.io.IOException;
import java.util.Deque;
import java.util.LinkedList;
import javax.activation.DataSource;
import org.apache.commons.mail.ByteArrayDataSource;
import org.apache.commons.mail.EmailConstants;
import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.HtmlEmail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
import slsafety.app.config.Email;
public class EmailSenderTask implements Runnable {
    public static final Logger logger = LoggerFactory.getLogger(EmailSenderTask.class);
    public static final int MAX_SIZE = 10;
    public Deque<Message> msgs = new LinkedList<>();
    public void addMessage(Message msg) {
        synchronized(msgs) {
            if(msgs.size() >= MAX_SIZE)
                msgs.removeFirst();
            msgs.add(msg);
            msgs.notify();
        }
    }
    @Override
    public void run() {
        try {
            while(!Thread.currentThread().isInterrupted()) {
                processMessages();
                synchronized(msgs) {
                    msgs.wait(30_000);
                }
            }
        } catch (InterruptedException ex) {
        }
    }
    public void processMessages() throws InterruptedException {
        while(true) {
            try {
                Message msg;
                synchronized(msgs) {
                    if(msgs.isEmpty())
                        return;
                    msg = msgs.removeFirst();
                }
                sendMessage(msg, TheApp.getTheApp().getConfig().email);
                Thread.sleep(5_000);
            } catch(EmailException | IOException ex) {
                logger.error("", ex);
            }
        }
    }
    public static void sendMessage(Message msg, Email cfg) throws EmailException, IOException {
        logger.info("Start sending email notification to {}", msg.to);
        HtmlEmail email = new HtmlEmail();
        email.setCharset(EmailConstants.UTF_8);
        email.setHostName(cfg.host);
        email.setAuthentication(cfg.login, cfg.password);
        email.setStartTLSEnabled(true);
        email.setStartTLSRequired(true);
        email.setSmtpPort(cfg.port);
        email.setSslSmtpPort(String.format("%d", cfg.port));
        email.setFrom(msg.from);
        email.addTo(msg.to);
        email.setSubject(msg.subject);
        String content = msg.content;
        if(cfg.addImage && msg.image != null) {
            DataSource ds = new ByteArrayDataSource(msg.image, "image/jpg");
            email.attach(ds, "photo.jpg", "Фото");
        }
        email.setHtmlMsg(content);
        email.send();
        logger.info("Send OK");
    }
}
