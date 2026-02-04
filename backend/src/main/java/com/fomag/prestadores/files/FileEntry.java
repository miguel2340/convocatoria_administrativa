package com.fomag.prestadores.files;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class FileEntry {
    String name;
    long sizeBytes;
    String modified;
    String downloadId;
}
