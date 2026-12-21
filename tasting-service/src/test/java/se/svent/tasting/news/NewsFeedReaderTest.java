package se.svent.tasting.news;

import org.junit.jupiter.api.Test;
import se.svent.tasting.news.NewsFeedReader.Headline;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// the reader needs no database, so this is a plain and fast unit test
class NewsFeedReaderTest {

    // a small feed like the ones the news sites send, the second item has an http link
    private static final String FEED = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Food news</title>
                <item>
                  <title><![CDATA[  New bistro   opens on Södermalm ]]></title>
                  <link>https://news.example.se/bistro</link>
                  <pubDate>Mon, 21 Dec 2026 10:00:00 +0000</pubDate>
                  <description>The whole article is never read</description>
                </item>
                <item>
                  <title>An old link</title>
                  <link>http://news.example.se/old</link>
                </item>
                <item>
                  <title>No date here</title>
                  <link>https://news.example.se/no-date</link>
                </item>
              </channel>
            </rss>
            """;

    // titles are cleaned, http links are skipped and a missing date stays empty
    @Test
    void readsTitlesLinksAndDates() {
        List<Headline> headlines = NewsFeedReader.read(FEED.getBytes(StandardCharsets.UTF_8));

        assertThat(headlines).hasSize(2);
        assertThat(headlines.get(0).title()).isEqualTo("New bistro opens on Södermalm");
        assertThat(headlines.get(0).url()).isEqualTo("https://news.example.se/bistro");
        assertThat(headlines.get(0).published())
                .isEqualTo(OffsetDateTime.of(2026, 12, 21, 10, 0, 0, 0, ZoneOffset.UTC));
        assertThat(headlines.get(1).published()).isNull();
    }

    // a feed with a doctype could make the parser read files on the server, so it is refused
    @Test
    void refusesDoctypes() {
        String evil = """
                <?xml version="1.0"?>
                <!DOCTYPE rss [<!ENTITY secret SYSTEM "file:///etc/passwd">]>
                <rss><channel><item><title>&secret;</title><link>https://x.se</link></item></channel></rss>
                """;

        assertThatThrownBy(() -> NewsFeedReader.read(evil.getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}