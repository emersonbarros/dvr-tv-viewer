import java.io.BufferedReader;
import java.io.FileReader;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * Renews the LG webOS Developer Mode session.
 * Usage: app_process / LgRenew <token-file>   -> GET ResetDevModeSession with the token
 *        app_process / LgRenew --probe        -> GET developer.lge.com home (TLS test, no token)
 * Prints "HTTP <code> result=<result> [errorCode=.. errorMsg=..]" (or ERR <exception>);
 * never prints the token or the raw body. Exit code: 0 on HTTP 200 with result=success, 1 otherwise.
 */
public class LgRenew {
    private static String field(CharSequence body, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + name + "\"\\s*:\\s*\"([^\"]{0,200})\"").matcher(body);
        return m.find() ? m.group(1) : "";
    }

    public static void main(String[] args) {
        try {
            String url;
            if (args.length == 1 && args[0].equals("--probe")) {
                url = "https://developer.lge.com/";
            } else if (args.length == 1) {
                BufferedReader r = new BufferedReader(new FileReader(args[0]));
                String token;
                try {
                    token = r.readLine();
                } finally {
                    r.close();
                }
                token = token == null ? "" : token.replaceAll("\\s", "");
                if (token.isEmpty()) {
                    System.out.println("ERR empty token file");
                    System.exit(1);
                }
                url = "https://developer.lge.com/secure/ResetDevModeSession.dev?sessionToken="
                        + URLEncoder.encode(token, "UTF-8");
            } else {
                System.out.println("ERR usage: LgRenew <token-file> | --probe");
                System.exit(2);
                return;
            }

            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(30000);
            c.setReadTimeout(30000);
            c.setInstanceFollowRedirects(false);
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            StringBuilder body = new StringBuilder();
            if (in != null) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1 && body.length() < 65536) {
                    body.append(new String(buf, 0, n, "UTF-8"));
                }
                in.close();
            }
            c.disconnect();
            // The API answers HTTP 200 even for a bad token; success is in the JSON:
            // {"result":"success",...} or {"result":"fail","errorCode":"ERR_005","errorMsg":"..."}.
            // Only these fields are printed, never the body (it could echo the token).
            String result = field(body, "result");
            String line = "HTTP " + code + " result=" + result;
            String err = field(body, "errorCode");
            if (!err.isEmpty()) line += " errorCode=" + err + " errorMsg=" + field(body, "errorMsg");
            System.out.println(line);
            System.exit(code == 200 && result.equals("success") ? 0 : 1);
        } catch (Throwable t) {
            String msg = String.valueOf(t.getMessage());
            if (msg.contains("sessionToken")) msg = "(message hidden: contains token)";
            System.out.println("ERR " + t.getClass().getName() + ": " + msg);
            System.exit(1);
        }
    }
}
