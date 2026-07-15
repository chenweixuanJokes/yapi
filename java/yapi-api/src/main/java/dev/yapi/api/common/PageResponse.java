package dev.yapi.api.common;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 分页响应体（成功路径通用包装）。
 *
 * @param list       当前页数据
 * @param total      总条数
 * @param page       当前页码（1-based）
 * @param size       每页大小
 * @param totalPages 总页数
 */
public record PageResponse<T>(
    @JsonProperty("list") List<T> list,
    @JsonProperty("total") long total,
    @JsonProperty("page") int page,
    @JsonProperty("size") int size,
    @JsonProperty("totalPages") int totalPages
) {

    public static <T> PageResponse<T> of(List<T> list, long total, int page, int size) {
        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        return new PageResponse<>(list, total, page, size, totalPages);
    }
}
