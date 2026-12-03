import { Loader2, Pencil, Plus, Trash2 } from "lucide-react";
import { useState, type FormEvent } from "react";

import {
  addEducation,
  deleteEducation,
  updateEducation,
} from "@/api/applicants";
import { getApiErrorMessage } from "@/api/errors";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { FormField } from "@/components/ui/form-field";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { emptyToNull, parseOptionalNumber } from "@/lib/form";
import { formatDateRange } from "@/lib/format";
import { DEGREE_LEVEL_OPTIONS, degreeLevelLabel } from "@/lib/profile-options";
import type {
  ApplicantProfile,
  DegreeLevel,
  Education,
  EducationPayload,
} from "@/types/applicant";

interface EducationSectionProps {
  profile: ApplicantProfile;
  onChanged: (profile: ApplicantProfile) => void;
  onReload: () => Promise<void>;
}

interface EducationFormValues {
  institution: string;
  degreeLevel: DegreeLevel | "";
  fieldOfStudy: string;
  country: string;
  startDate: string;
  endDate: string;
  gpa: string;
  gradingScale: string;
}

const EMPTY_FORM: EducationFormValues = {
  institution: "",
  degreeLevel: "",
  fieldOfStudy: "",
  country: "",
  startDate: "",
  endDate: "",
  gpa: "",
  gradingScale: "",
};

export function EducationSection({
  profile,
  onChanged,
  onReload,
}: EducationSectionProps) {
  const [form, setForm] = useState<{
    id: string | null;
    values: EducationFormValues;
  } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  function updateValue<K extends keyof EducationFormValues>(
    field: K,
    value: EducationFormValues[K],
  ) {
    setForm((current) =>
      current
        ? { ...current, values: { ...current.values, [field]: value } }
        : current,
    );
  }

  function startCreate() {
    setError(null);
    setDeletingId(null);
    setForm({ id: null, values: EMPTY_FORM });
  }

  function startEdit(education: Education) {
    setError(null);
    setDeletingId(null);
    setForm({ id: education.id, values: toFormValues(education) });
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form) {
      return;
    }
    setError(null);

    const { values } = form;
    if (
      !values.institution.trim() ||
      !values.fieldOfStudy.trim() ||
      !values.startDate
    ) {
      setError("Institution, field of study and start date are required.");
      return;
    }
    if (values.degreeLevel === "") {
      setError("Degree level is required.");
      return;
    }
    if (values.endDate && values.endDate < values.startDate) {
      setError("End date cannot be before the start date.");
      return;
    }

    const gpa = parseOptionalNumber(values.gpa);
    const gradingScale = parseOptionalNumber(values.gradingScale);
    if (Number.isNaN(gpa) || Number.isNaN(gradingScale)) {
      setError("GPA and grading scale must be numbers.");
      return;
    }
    if ((gpa === null) !== (gradingScale === null)) {
      setError("GPA and grading scale must be provided together.");
      return;
    }

    const payload: EducationPayload = {
      institution: values.institution.trim(),
      degreeLevel: values.degreeLevel,
      fieldOfStudy: values.fieldOfStudy.trim(),
      country: emptyToNull(values.country),
      startDate: values.startDate,
      endDate: emptyToNull(values.endDate),
      gpa,
      gradingScale,
    };

    setIsSaving(true);
    try {
      const updated = form.id
        ? await updateEducation(form.id, payload)
        : await addEducation(payload);
      onChanged(updated);
      setForm(null);
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, "Unable to save this education entry."),
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(id: string) {
    setError(null);
    setIsDeleting(true);
    try {
      await deleteEducation(id);
      setDeletingId(null);
      await onReload();
    } catch (deleteError) {
      setError(
        getApiErrorMessage(deleteError, "Unable to delete this education entry."),
      );
    } finally {
      setIsDeleting(false);
    }
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div>
            <CardTitle>Education</CardTitle>
            <CardDescription>
              Degrees and diplomas you have completed or are currently studying.
            </CardDescription>
          </div>
          {form ? null : (
            <Button variant="outline" size="sm" onClick={startCreate}>
              <Plus className="size-4" />
              Add
            </Button>
          )}
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {form ? (
          <form
            className="space-y-4 rounded-lg border p-4"
            onSubmit={handleSubmit}
            noValidate
          >
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField id="educationInstitution" label="Institution">
                <Input
                  id="educationInstitution"
                  placeholder="BRAC University"
                  value={form.values.institution}
                  onChange={(event) =>
                    updateValue("institution", event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationDegreeLevel" label="Degree level">
                <Select
                  id="educationDegreeLevel"
                  value={form.values.degreeLevel}
                  onChange={(event) =>
                    updateValue(
                      "degreeLevel",
                      event.target.value as DegreeLevel | "",
                    )
                  }
                >
                  <option value="">Select a degree level</option>
                  {DEGREE_LEVEL_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
              </FormField>

              <FormField id="educationFieldOfStudy" label="Field of study">
                <Input
                  id="educationFieldOfStudy"
                  placeholder="Computer Science"
                  value={form.values.fieldOfStudy}
                  onChange={(event) =>
                    updateValue("fieldOfStudy", event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationCountry" label="Country">
                <Input
                  id="educationCountry"
                  placeholder="Bangladesh"
                  value={form.values.country}
                  onChange={(event) =>
                    updateValue("country", event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationStartDate" label="Start date">
                <Input
                  id="educationStartDate"
                  type="date"
                  value={form.values.startDate}
                  onChange={(event) =>
                    updateValue("startDate", event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationEndDate" label="End date">
                <Input
                  id="educationEndDate"
                  type="date"
                  value={form.values.endDate}
                  onChange={(event) =>
                    updateValue("endDate", event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationGpa" label="GPA">
                <Input
                  id="educationGpa"
                  type="number"
                  min="0"
                  step="0.01"
                  inputMode="decimal"
                  placeholder="3.75"
                  value={form.values.gpa}
                  onChange={(event) => updateValue("gpa", event.target.value)}
                />
              </FormField>

              <FormField id="educationGradingScale" label="Grading scale">
                <Input
                  id="educationGradingScale"
                  type="number"
                  min="0"
                  step="0.01"
                  inputMode="decimal"
                  placeholder="4.00"
                  value={form.values.gradingScale}
                  onChange={(event) =>
                    updateValue("gradingScale", event.target.value)
                  }
                />
              </FormField>
            </div>

            <div className="flex justify-end gap-2">
              <Button
                type="button"
                variant="outline"
                onClick={() => {
                  setForm(null);
                  setError(null);
                }}
                disabled={isSaving}
              >
                Cancel
              </Button>
              <Button type="submit" disabled={isSaving}>
                {isSaving ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Saving...
                  </>
                ) : (
                  "Save education"
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {profile.educations.length === 0 && !form ? (
          <p className="text-muted-foreground text-sm">
            No education added yet.
          </p>
        ) : null}

        <ul className="space-y-3">
          {profile.educations.map((education) => (
            <li key={education.id} className="rounded-lg border p-4">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="space-y-1">
                  <p className="font-medium">{education.institution}</p>
                  <p className="text-muted-foreground text-sm">
                    {degreeLevelLabel(education.degreeLevel)} ·{" "}
                    {education.fieldOfStudy}
                    {education.country ? ` · ${education.country}` : ""}
                  </p>
                  <p className="text-muted-foreground text-sm">
                    {formatDateRange(education.startDate, education.endDate)}
                    {education.gpa != null && education.gradingScale != null
                      ? ` · GPA ${education.gpa}/${education.gradingScale}`
                      : ""}
                  </p>
                </div>
                <div className="flex gap-1">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => startEdit(education)}
                  >
                    <Pencil className="size-4" />
                    Edit
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => setDeletingId(education.id)}
                  >
                    <Trash2 className="size-4" />
                    Delete
                  </Button>
                </div>
              </div>

              {deletingId === education.id ? (
                <div className="bg-muted/50 mt-3 flex flex-col gap-2 rounded-md p-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="text-sm">Delete this education entry?</p>
                  <div className="flex gap-2">
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(education.id)}
                      disabled={isDeleting}
                    >
                      {isDeleting ? (
                        <Loader2 className="size-4 animate-spin" />
                      ) : null}
                      Delete
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => setDeletingId(null)}
                      disabled={isDeleting}
                    >
                      Cancel
                    </Button>
                  </div>
                </div>
              ) : null}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

function toFormValues(education: Education): EducationFormValues {
  return {
    institution: education.institution,
    degreeLevel: education.degreeLevel,
    fieldOfStudy: education.fieldOfStudy,
    country: education.country ?? "",
    startDate: education.startDate,
    endDate: education.endDate ?? "",
    gpa: education.gpa != null ? String(education.gpa) : "",
    gradingScale:
      education.gradingScale != null ? String(education.gradingScale) : "",
  };
}
