package slsafety.web.arc;
import gc.Camera;
import gc.User;
import java.io.Serializable;
public class ArcCam implements Serializable {
    private static final long serialVersionUID = 1L;
    public User user;
    public Camera cam;
    public ArcCam() {
    }
    public ArcCam(User user, Camera cam) {
        this.user = user;
        this.cam = cam;
    }
};
