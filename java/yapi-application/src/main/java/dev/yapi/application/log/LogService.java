package dev.yapi.application.log;

import com.fasterxml.jackson.databind.JsonNode;
import dev.yapi.api.common.PageResponse;
import dev.yapi.domain.log.Log;
import dev.yapi.domain.log.LogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LogService {

    private final LogRepository repo;

    public LogService(LogRepository repo) {
        this.repo = repo;
    }

    public dev.yapi.domain.log.Log record(long uid, String username, String type, long typeid, String content, JsonNode data) {
        return repo.save(new dev.yapi.domain.log.Log(null, uid, typeid, type, content, username, data, null));
    }

    public PageResponse<Log> listByType(String type, long typeid, int page, int size) {
        List<Log> list = repo.findByTypeAndTypeid(type, typeid, page, size);
        long total = repo.countByTypeAndTypeid(type, typeid);
        return PageResponse.of(list, total, page, size);
    }

    public PageResponse<Log> listByUid(long uid, int page, int size) {
        List<Log> list = repo.findByUid(uid, page, size);
        long total = repo.countByUid(uid);
        return PageResponse.of(list, total, page, size);
    }
}
