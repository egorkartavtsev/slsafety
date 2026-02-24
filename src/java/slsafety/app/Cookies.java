package slsafety.app;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import javax.servlet.http.Cookie;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.http.WebResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class Cookies {
    static final Logger logger = LoggerFactory.getLogger(Cookies.class);
	public static final String getLastUser() {
		WebRequest webRequest = (WebRequest) RequestCycle.get().getRequest();
		String lastUser = "";
		Cookie cookie = webRequest.getCookie("slsafety.lu");
		if (cookie != null) {
			try {
				lastUser = URLDecoder.decode(cookie.getValue(), "UTF-8");
			} catch (UnsupportedEncodingException ex) {
				logger.error("Не удалось получить cookie:lu", ex);
			}
		}
		return lastUser;
	}
	public static final void setLastUser(String lastUser) {
		try {
			String enc = URLEncoder.encode(lastUser, "UTF-8");
			Cookie cookie = new Cookie("slsafety.lu", enc);
			cookie.setMaxAge(7 * 24 * 60 * 60);
			cookie.setPath("/");
			WebResponse response = (WebResponse)RequestCycle.get().getResponse();
			response.addCookie(cookie);
		} catch(Exception ex) {
			logger.error("Не удалось установить cookie:lu", ex);
		}
	}
}
