package slsafety.web;
import org.apache.wicket.resource.FileSystemResourceReference;
class ImageResource extends FileSystemResourceReference {
    public ImageResource() {
        super("filesystem");
    }
}
