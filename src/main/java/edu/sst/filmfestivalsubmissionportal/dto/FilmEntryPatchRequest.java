package edu.sst.filmfestivalsubmissionportal.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.filmfestivalsubmissionportal.validation.ExplicitNullCheckable;
import edu.sst.filmfestivalsubmissionportal.validation.NoExplicitNulls;
import edu.sst.filmfestivalsubmissionportal.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@NoExplicitNulls
public class FilmEntryPatchRequest implements ExplicitNullCheckable {

    @TrimmedLength(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
    private String title;
    private boolean titlePresent;

    @TrimmedLength(min = 5, max = 1000, message = "Synopsis must be between 5 and 1000 characters after trimming")
    private String synopsis;
    private boolean synopsisPresent;

    @Size(max = 10, message = "Tags must contain at most 10 items")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;
    private boolean tagsPresent;

    @Positive(message = "Owner ID must be a positive integer")
    private Long ownerId;
    private boolean ownerIdPresent;

    public FilmEntryPatchRequest() {
    }

    public String title() {
        return title;
    }

    public boolean hasTitle() {
        return titlePresent;
    }

    @JsonSetter(value = "title", nulls = Nulls.SET)
    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public String synopsis() {
        return synopsis;
    }

    public boolean hasSynopsis() {
        return synopsisPresent;
    }

    @JsonSetter(value = "synopsis", nulls = Nulls.SET)
    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
        this.synopsisPresent = true;
    }

    public List<String> tags() {
        return tags;
    }

    public boolean hasTags() {
        return tagsPresent;
    }

    @JsonSetter(value = "tags", nulls = Nulls.SET)
    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    public Long ownerId() {
        return ownerId;
    }

    public boolean hasOwnerId() {
        return ownerIdPresent;
    }

    @JsonSetter(value = "ownerId", nulls = Nulls.SET)
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    @Override
    public Map<String, String> explicitNullErrors() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (titlePresent && title == null) {
            errors.put("title", "Title must not be null");
        }
        if (synopsisPresent && synopsis == null) {
            errors.put("synopsis", "Synopsis must not be null");
        }
        if (tagsPresent && tags == null) {
            errors.put("tags", "Tags must not be null");
        }
        if (ownerIdPresent && ownerId == null) {
            errors.put("ownerId", "Owner ID must not be null");
        }
        return errors;
    }
}
