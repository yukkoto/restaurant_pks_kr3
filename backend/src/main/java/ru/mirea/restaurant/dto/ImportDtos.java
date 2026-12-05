package ru.mirea.restaurant.dto;
import jakarta.validation.constraints.NotNull;
import java.util.*;
public final class ImportDtos {
    public enum Mode { CREATE_ONLY, UPDATE_BY_CODE }
    public record RowIssue(long row,String message) { }
    public record Preview(UUID previewId,int totalRows,int validRows,int invalidRows,List<RowIssue> issues) { }
    public record ApplyRequest(@NotNull UUID previewId) { }
    public record Result(int totalRows,int created,int updated,int skipped,List<RowIssue> issues) { }
}
