package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@AllArgsConstructor
@Builder
public class PageResponseDto<T> {
    List<T> content;
    int page;
    int limit;
    long totalElements;
    int totalPages;
}
