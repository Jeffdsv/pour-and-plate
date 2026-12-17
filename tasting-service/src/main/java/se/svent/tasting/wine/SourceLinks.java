package se.svent.tasting.wine;

import com.anthropic.models.messages.Message;

import java.net.URI;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// small helpers for the links ai answers are built on
public final class SourceLinks {

    private SourceLinks() {
    }

    // the short name of the site, like decanter.com, empty stays empty
    public static String site(String url) {
        if (url == null) {
            return null;
        }
        try {
            String host = URI.create(url).getHost();
            return host == null ? url : host.replaceFirst("^www\\.", "");
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    // every link an answer with web search cites, in the order they appear
    public static Set<String> cited(Message message) {
        Set<String> urls = new LinkedHashSet<>();
        message.content().stream()
                .flatMap(block -> block.text().stream())
                .flatMap(text -> text.citations().stream().flatMap(List::stream))
                .flatMap(citation -> citation.webSearchResultLocation().stream())
                .forEach(location -> urls.add(location.url()));
        return urls;
    }

    // a link is trusted when it is https and one of the links the web search really cited
    public static boolean trusted(String url, Collection<String> cited) {
        if (url == null || !url.startsWith("https://")) {
            return false;
        }
        Set<String> clean = cited.stream().map(SourceLinks::withoutSlash).collect(Collectors.toSet());
        return clean.contains(withoutSlash(url));
    }

    // small differences do not count: big or small letters in the host, a part after #, a slash at the end
    private static String withoutSlash(String url) {
        String clean = url.strip();
        int hash = clean.indexOf('#');
        if (hash >= 0) {
            clean = clean.substring(0, hash);
        }
        if (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        int path = clean.indexOf('/', "https://".length());
        return path < 0
                ? clean.toLowerCase(java.util.Locale.ROOT)
                : clean.substring(0, path).toLowerCase(java.util.Locale.ROOT) + clean.substring(path);
    }
}