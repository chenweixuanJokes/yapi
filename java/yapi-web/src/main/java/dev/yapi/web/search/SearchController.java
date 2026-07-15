package dev.yapi.web.search;

import dev.yapi.application.search.SearchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Search", description = "全局搜索")
@RestController
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/api/v1/search")
    public Map<String, Object> search(@RequestParam String q) {
        return searchService.search(q);
    }

    @GetMapping("/api/v1/users/search")
    public List<?> searchUsers(@RequestParam String q) {
        return searchService.searchUsers(q);
    }
}
