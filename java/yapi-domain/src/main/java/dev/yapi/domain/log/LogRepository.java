package dev.yapi.domain.log;

import java.util.List;

public interface LogRepository {
    Log save(Log log);
    List<Log> findByTypeAndTypeid(String type, long typeid, int page, int size);
    long countByTypeAndTypeid(String type, long typeid);
    List<Log> findByUid(long uid, int page, int size);
    long countByUid(long uid);
}
