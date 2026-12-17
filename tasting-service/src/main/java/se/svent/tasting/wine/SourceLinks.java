package se.svent.tasting.wine;

import com.anthropic.models.messages.Message;

import java.net.URI;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// small helpers for the links ai answers are built on
final class SourceLinks {

    private SourceLinks() {
    }

    // the short name of the site, like decanter.com, empty stays empty
    static String site(String url) {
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
    static Set<String> cited(Message message) {
        Set<String> urls = new LinkedHashSet<>();
        message.content().stream()
                .flatMap(block -> block.text().stream())
                .flatMap(text -> text.citations().stream().flatMap(List::stream))
                .flatMap(citation -> citation.webSearchResultLocation().stream())
                .forEach(location -> urls.add(location.url()));
        return urls;
    }

    // a link is trusted when it is https and one of the links the web search really cited
    static boolean trusted(String url, Collection<String> cited) {
        if (url == null || !url.startsWith("https://")) {
            return false;
        }
        Set<String> clean = cited.stream().map(SourceLinks::withoutSlash).collect(Collectors.toSet());
        return clean.contains(withoutSlash(url));
    }

    // the same link with or without a slash at the end counts as the same
    private static String withoutSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}