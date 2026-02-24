package slsafety.app.config;
import java.io.Serializable;
public class Reaction implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public String name;
    public String comment;
    public Reaction(int id, String name, String comment) {
        this.id = id;
        this.name = name;
        this.comment = comment;
    }
}
