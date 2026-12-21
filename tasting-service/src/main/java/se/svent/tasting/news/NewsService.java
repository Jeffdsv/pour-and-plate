package se.svent.tasting.news;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import se.svent.tasting.news.NewsFeedReader.Headline;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

// fetches food and wine headlines a few times a day and gives the newest to the start page
@Service
public class NewsService {

    private static final Logger log = LoggerFactory.getLogger(NewsService.class);

    // one news site and its rss feed
    record Feed(String source, String url) {
    }

    // the feeds we read, removing a line here stops a feed
    // we only keep the headline and the link, the article and its pictures stay on their site
    static final List<Feed> FEEDS = List.of(
            new Feed("Restaurangvärlden", "https://www.restaurangvarlden.se/feed"),
            new Feed("Besöksliv", "https://www.besoksliv.se/feed"),
            new Feed("Decanter", "https://www.decanter.com/feeds/articletype/news/"));

    // one headline for the start page
    public record NewsItem(String title, String url, String source, OffsetDateTime date) {
    }

    private final JdbcTemplate jdbc;
    private final RestClient web;

    public NewsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;

        // a slow news site must never hang the app, so every request has a time limit
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(10));
        timeouts.setReadTimeout(Duration.ofSeconds(20));

        // the user agent tells the news sites who is reading their feed
        this.web = RestClient.builder()
                .requestFactory(timeouts)
                .defaultHeader("User-Agent", "PourAndPlate/1.0 (+https://pourandplate.se)")
                .build();
    }

    // the newest headlines from every feed together
    public List<NewsItem> latest(int limit) {
        return jdbc.query("""
                SELECT title, url, source, published_at
                FROM news_item
                ORDER BY published_at DESC
                LIMIT ?
                """, (rs, row) -> new NewsItem(rs.getString("title"), rs.getString("url"),
                rs.getString("source"), rs.getObject("published_at", OffsetDateTime.class)), limit);
    }

    // a minute after start and then every three hours, one broken feed never stops the others
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT3H")
    public void refresh() {
        for (Feed feed : FEEDS) {
            try {
                byte[] xml = web.get().uri(feed.url()).retrieve().body(byte[].class);
                int added = save(feed, NewsFeedReader.read(xml));
                log.info("news from {}: {} new headlines", feed.source(), added);
            } catch (RuntimeException e) {
                log.warn("could not read the news from {}: {}", feed.source(), e.getMessage());
            }
        }
        // old headlines are not news anymore
        jdbc.update("DELETE FROM news_item WHERE published_at < now() - interval '60 days'");
    }

    // saves the headlines we do not have yet and answers how many were new
    private int save(Feed feed, List<Headline> headlines) {
        OffsetDateTime now = OffsetDateTime.now();
        int added = 0;
        for (Headline headline : headlines) {
            // a missing date or a date in the future counts as now
            OffsetDateTime published = headline.published() == null || headline.published().isAfter(now)
                    ? now
                    : headline.published();
            added += jdbc.update("""
                    INSERT INTO news_item (source, title, url, published_at)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT (url) DO NOTHING
                    """, feed.source(), headline.title(), headline.url(), published);
        }
        return added;
    }
}