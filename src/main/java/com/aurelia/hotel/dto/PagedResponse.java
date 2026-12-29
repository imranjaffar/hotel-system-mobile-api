package com.aurelia.hotel.dto;

import java.util.List;

public class PagedResponse<T> {
        private List<T> items;
        private int page;
        private int size;
        private long totalItems;
        private int totalPages;

        public PagedResponse() {}

        public PagedResponse(List<T> items, int page, int size, long totalItems, int totalPages) {
            this.items = items;
            this.page = page;
            this.size = size;
            this.totalItems = totalItems;
            this.totalPages = totalPages;
        }

        public List<T> items() { return items; }
        public List<T> getItems() { return items; }
        public void setItems(List<T> items) { this.items = items; }

        public int page() { return page; }
        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }

        public int size() { return size; }
        public int getSize() { return size; }
        public void setSize(int size) { this.size = size; }

        public long totalItems() { return totalItems; }
        public long getTotalItems() { return totalItems; }
        public void setTotalItems(long totalItems) { this.totalItems = totalItems; }

        public long totalElements() { return totalItems; }
        public long getTotalElements() { return totalItems; }

        public int totalPages() { return totalPages; }
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
}
