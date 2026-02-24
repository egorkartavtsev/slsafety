package slgates.web.netsearch;
import java.io.Serializable;
import java.nio.charset.Charset;
public class Moniker {
	public static class HostPort implements Serializable {
		public String host;
		public int port;
	}
	public static long djb2(String str) {
		long hash = 5381;
		byte[] bytes = str.getBytes(Charset.forName("ascii"));
		for(int c : bytes) {
			hash = ((hash << 5) + hash) ^ (c & 0xFF);
		}
		return hash & 0xFFFFFFFFL;
	}
	public static String getMkHash(String mk) {
		int i = mk.indexOf("host{");
		if (i != -1) {
			int j = mk.indexOf("~ItemMoniker", i);
			if (j != -1)
				mk = mk.substring(0, i) + mk.substring(j);
		}
		return String.format("%08x", djb2(mk));
	}
	public static String addHost(String mk, String host) {
		int pos = mk.indexOf("~");
		if (pos >= 0) {
			mk = String.format("%shost{http://%s}%s",
				mk.substring(0, pos),
				host, mk.substring(pos));
		}
		return mk;
	}
	public static HostPort extractHostAndPort(String mk) {
		final String mkStart = "ComMoniker:ComMoniker:NetMoniker:,GCITY:";
		final String hostStart = "host{http://";
		int nPosStart = mk.indexOf(mkStart);
		if (nPosStart < 0)
			return null;
		nPosStart = mk.indexOf(hostStart, nPosStart + mkStart.length());
		if (nPosStart < 0)
			return null;
		nPosStart += hostStart.length();
		int nPosEnd = mk.indexOf("}", nPosStart);
		if (nPosEnd < 0)
			return null;
		String hostAndPort = mk.substring(nPosStart, nPosEnd);
		int nPosPort = hostAndPort.indexOf(":");
		if (nPosPort < 0)
			return null;
		HostPort hp = new HostPort();
		hp.host = hostAndPort.substring(0, nPosPort);
		String port = hostAndPort.substring(nPosPort + 1);
		try {
			hp.port = Integer.parseInt(port);
			return hp;
		} catch(Exception ex) {
		}
		return null;
	}
}
