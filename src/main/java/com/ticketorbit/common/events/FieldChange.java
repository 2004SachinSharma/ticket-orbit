package com.ticketorbit.common.events;

public record FieldChange(String field, String oldValue, String newValue) {}