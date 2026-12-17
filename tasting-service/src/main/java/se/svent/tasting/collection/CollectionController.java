package se.svent.tasting.collection;

import com.anthropic.errors.AnthropicException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import se.svent.tasting.collection.CollectionService.CollectionPage;
import se.svent.tasting.collection.CollectionService.CollectionSummary;
import se.svent.tasting.collection.CollectionService.SearchTarget;

import java.util.List;

@RestController
public class CollectionController {

    private static final Logger log = LoggerFactory.getLogger(CollectionController.class);

    // what the admin sends to keep or remove a place
    public record StatusRequest(@Pattern(regexp = "KEPT|REMOVED|SUGGESTED") String status) {
    }

    // how many new places one search added
    public record SearchResult(int added) {
    }

    private final CollectionService collections;
    private final CollectionFinderService finder;
    private final String apiKey;

    public CollectionController(CollectionService collections, CollectionFinderService finder,
                                @Value("${app.ai.api-key}") String apiKey) {
        this.collections = collections;
        this.finder = finder;
        this.apiKey = apiKey;
    }

    // GET /api/collections
    // every list, for the start page
    @GetMapping("/api/collections")
    public List<CollectionSummary> all() {
        return collections.all();
    }

    // GET /api/collections/best-lunch-stockholm
    // one list with only the kept places
    @GetMapping("/api/collections/{slug}")
    public CollectionPage page(@PathVariable String slug) {
        return collections.page(slug, false).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // GET /api/admin/collections/best-lunch-stockholm
    // the admin sees every place, suggested and removed too
    @GetMapping("/api/admin/collections/{slug}")
    public CollectionPage adminPage(@PathVariable String slug) {
        return collections.page(slug, true).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // POST /api/admin/collections/best-lunch-stockholm/search
    // the ai searches the food sites and saves what it finds as suggestions
    @PostMapping("/api/admin/collections/{slug}/search")
    public SearchResult search(@PathVariable String slug) {
        SearchTarget target = collections.target(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the AI is turned off");
        }
        try {
            return new SearchResult(collections.saveFound(target.id(), finder.find(target.hint())));
        } catch (AnthropicException | IllegalStateException e) {
            log.warn("collection search failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "the search failed, try again later");
        }
    }

    // PUT /api/admin/collections/places/5 with {"status":"KEPT"}
    // the admin keeps or removes one place
    @PutMapping("/api/admin/collections/places/{id}")
    public void setStatus(@PathVariable long id, @Valid @RequestBody StatusRequest request) {
        if (!collections.setStatus(id, request.status())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}