package com.yys.entity.task;

import lombok.Data;

@Data
public class Point {
    private Double x;
    private Double y;

    public Point(double x, double y) {
        this.x = x;
        this.y = y;
    }
}
