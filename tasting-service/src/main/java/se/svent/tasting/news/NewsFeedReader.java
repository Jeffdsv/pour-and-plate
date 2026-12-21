package se.svent.tasting.news;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

// reads the headlines from one rss feed, only the title, the link and the date are kept
final class NewsFeedReader {

    // the newest headlines of one feed are enough for the start page
    static final int MAX_ITEMS = 20;

    // one headline, published is null when the feed has no date we can read
    record Headline(String title, String url, OffsetDateTime published) {
    }

    private NewsFeedReader() {
    }

    // every item in the feed with a title and a safe link, the newest first like in the feed
    static List<Headline> read(byte[] xml) {
        NodeList items = parse(xml).getElementsByTagName("item");
        List<Headline> headlines = new ArrayList<>();

        for (int i = 0; i < items.getLength() && headlines.size() < MAX_ITEMS; i++) {
            Element item = (Element) items.item(i);
            String title = clean(text(item, "title"));
            String url = text(item, "link").strip();

            // a headline without a title or with a link that is not https is skipped
            if (title.isEmpty() || !url.startsWith("https://") || url.length() > 500) {
                continue;
            }
            headlines.add(new Headline(title, url, date(text(item, "pubDate"))));
        }
        return headlines;
    }

    // the xml as a tree, doctypes are refused so a feed can never make the parser read local files
    private static Document parse(byte[] xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            // a quiet handler, a broken feed becomes our exception instead of text in the console
            builder.setErrorHandler(new DefaultHandler());
            return builder.parse(new ByteArrayInputStream(xml));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("not a feed we can read: " + e.getMessage(), e);
        }
    }

    // the text of the first child with this name, empty when it is missing
    private static String text(Element parent, String name) {
        Node node = parent.getElementsByTagName(name).item(0);
        return node == null ? "" : node.getTextContent();
    }

    // one line without extra spaces, cut at 300 letters to fit the column
    private static String clean(String title) {
        String line = title.strip().replaceAll("\\s+", " ");
        return line.length() > 300 ? line.substring(0, 297) + "..." : line;
    }

    // rss dates look like Mon, 21 Dec 2026 10:00:00 +0000
    private static OffsetDateTime date(String text) {
        try {
            return OffsetDateTime.parse(text.strip(), DateTimeFormatter.RFC_1123_DATE_TIME);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}