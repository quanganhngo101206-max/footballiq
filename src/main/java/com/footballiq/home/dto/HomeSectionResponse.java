package com.footballiq.home.dto;

import java.util.List;

public record HomeSectionResponse<T>(String status,
                                     List<T> items){

}
