package slsafety.app.config;
import java.io.Serializable;
import org.json.JSONObject;
public class Params implements Serializable {
    private static final long serialVersionUID = 1L;
    public String ffmpegPath;
    public int theme = 0;
    public Boolean arcStandby = false;
    public Boolean arcResize = false;
    public Boolean arcFlip = true;
    public Boolean arcLog = false;
    public String dataPath = "c:/slsafety/data/";
    public void get(JSONObject jparams) {
        ffmpegPath = Config.get(jparams, "ffmpegPath", "");
        theme = Config.get(jparams, "theme", 0);
        arcResize = Config.get(jparams, "arcResize", arcResize);
        arcFlip = Config.get(jparams, "arcFlip", arcFlip);
        arcLog = Config.get(jparams, "arcLog", arcLog);
        arcStandby = Config.get(jparams, "arcStandby", arcStandby);
        dataPath = Config.get(jparams, "dataPath", dataPath);
    }
    public void put(JSONObject jparams) {
        jparams.put("ffmpegPath", ffmpegPath);
        jparams.put("theme", theme);
        jparams.put("arcResize", arcResize);
        jparams.put("arcFlip", arcFlip);
        jparams.put("arcLog", arcLog);
        jparams.put("arcStandby", arcStandby);
        jparams.put("dataPath", dataPath);
    }
}
