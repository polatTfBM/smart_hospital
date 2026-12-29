package com.polat.smarthospital.dto;

import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.JpaSort;

/** Liste ekranlarının adres parametreleri: arama, filtre, sıralama ve sayfa. */
public record ListQuery(String q, String filter, String sort, String dir, Integer page) {

    private static final int PAGE_SIZE = 10;
    private static final String DEFAULT_SORT = "name";

    public ListQuery {
        q = q == null ? "" : q.strip();
        filter = filter == null ? "" : filter.strip();
        sort = sort == null || sort.isBlank() ? DEFAULT_SORT : sort;
        dir = "desc".equals(dir) ? "desc" : "asc";
        page = page == null || page < 0 ? 0 : page;
    }

    /**
     * Sıralama alanını yalnızca izin verilenlerden seçer; bilinmeyen değer ada göre sıralar.
     *
     * @param sortExpressions ekrandaki sıralama adı ile JPQL ifadelerinin eşlemesi
     */
    public Pageable toPageable(Map<String, String[]> sortExpressions) {
        String[] expressions = sortExpressions.getOrDefault(sort, sortExpressions.get(DEFAULT_SORT));
        Sort.Direction direction = "desc".equals(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, PAGE_SIZE, JpaSort.unsafe(direction, expressions));
    }

    /** Sıralama seçilmemişse en yeni kaydı üste getirir; ekranda "date" sıralaması tanımlı olmalıdır. */
    public ListQuery newestFirst(String requestedSort) {
        return requestedSort == null || requestedSort.isBlank() ? new ListQuery(q, filter, "date", "desc", page) : this;
    }

    /** Başlığa yeniden tıklanınca uygulanacak yön. */
    public String nextDir(String column) {
        return sort.equals(column) && "asc".equals(dir) ? "desc" : "asc";
    }

    /** Ekran okuyucular için sütunun sıralama durumu. */
    public String ariaSort(String column) {
        if (!sort.equals(column)) {
            return "none";
        }
        return "asc".equals(dir) ? "ascending" : "descending";
    }

    public boolean filtered() {
        return !q.isEmpty() || !filter.isEmpty();
    }
}
