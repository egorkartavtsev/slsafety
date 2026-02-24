package slsafety.app;
import java.util.HashMap;
public class StatData {
    public static class Counts {
        public int total = 0;
        public int attentions = 0;
        public int false_alarms = 0;
        public int reactions = 0;
        public int no_marks = 0;
    }
    public int total = 0;
    public int total_attentions = 0;
    public int total_false_alarms = 0;
    public int total_reactions = 0;
    public int total_no_marks = 0;
    public HashMap<Integer, Counts> wsCount = new HashMap<>();
    public HashMap<Integer, Counts> siteCount = new HashMap<>();
}
