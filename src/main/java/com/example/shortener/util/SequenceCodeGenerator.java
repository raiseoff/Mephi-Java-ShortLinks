package com.example.shortener.util;

public class SequenceCodeGenerator implements CodeGenerator {
    private long counter;

    public SequenceCodeGenerator(long start) { this.counter = start; }

    @Override
    public String next() { return Base62.encode(++counter); }
}