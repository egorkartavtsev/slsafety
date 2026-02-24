package slsafety.email;
public class Message implements Cloneable {
    public String from;
    public String subject;
    public String to;
    public String content;
    public byte[] image;
    @Override
    public Message clone() {
        Message clone = new Message();
        clone.from = from;
        clone.subject = subject;
        clone.to = to;
        clone.content = content;
        clone.image = image;
        return clone;
    }
}
