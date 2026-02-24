package slsafety.app;
import java.util.ArrayList;
public class DailyStatData {
    public long begin_time;
    public long end_time;
    public int maxDayCount = 0;
    public int maxHourCount = 0;
    public int dayCount;
    public int hourCount;
    public int[] countsByDay;
    public int[] countsByHour;
    public ArrayList<LocStat> locCounts;
}
