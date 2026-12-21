package se.svent.tasting.news;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.svent.tasting.news.NewsService.NewsItem;

import java.util.List;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService news;

    public NewsController(NewsService news) {
        this.news = news;
    }

    // GET /api/news?limit=8
    // the newest headlines for the start page, open to everyone
    @GetMapping
    public List<NewsItem> latest(@RequestParam(defaultValue = "8") int limit) {
        // never fewer than 1 or more than 30, whatever the address says
        return news.latest(Math.clamp(limit, 1, 30));
    }
}