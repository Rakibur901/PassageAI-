import { Loader2, Pencil, Plus, Trash2 } from "lucide-react";
import { useState, type FormEvent } from "react";

import {
  addWorkExperience,
  deleteWorkExperience,
  updateWorkExperience,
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
import { Textarea } from "@/components/ui/textarea";
import { emptyToNull } from "@/lib/form";
import { formatDateRange } from "@/lib/format";
import type {
  ApplicantProfile,
  WorkExperience,
  WorkExperiencePayload,
} from "@/types/applicant";

interface WorkExperienceSectionProps {
  profile: ApplicantProfile;
  onChanged: (profile: ApplicantProfile) => void;
  onReload: () => Promise<void>;
}

interface WorkFormValues {
  employer: string;
  jobTitle: string;
  startDate: string;
  endDate: string;
  current: boolean;
  description: string;
}

const EMPTY_FORM: WorkFormValues = {
  employer: "",
  jobTitle: "",
  startDate: "",
  endDate: "",
  current: false,
  description: "",
};

export function WorkExperienceSection({
  profile,
  onChanged,
  onReload,
}: WorkExperienceSectionProps) {
  const [form, setForm] = useState<{
    id: string | null;
    values: WorkFormValues;
  } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  function updateValue<K extends keyof WorkFormValues>(
    field: K,
    value: WorkFormValues[K],
  ) {
    setForm((current) =>
      current
        ? { ...current, values: { ...current.values, [field]: value } }
        : current,
    );
  }

  function updateCurrent(checked: boolean) {
    setForm((current) =>
      current
        ? {
            ...current,
            values: {
              ...current.values,
              current: checked,
              endDate: checked ? "" : current.values.endDate,
            },
          }
        : current,
    );
  }

  function startCreate() {
    setError(null);
    setDeletingId(null);
    setForm({ id: null, values: EMPTY_FORM });
  }

  function startEdit(workExperience: WorkExperience) {
    setError(null);
    setDeletingId(null);
    setForm({ id: workExperience.id, values: toFormValues(workExperience) });
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form) {
      return;
    }
    setError(null);

    const { values } = form;
    if (!values.employer.trim() || !values.jobTitle.trim() || !values.startDate) {
      setError("Employer, job title and start date are required.");
      return;
    }
    if (!values.current && !values.endDate) {
      setError("End date is required unless this is your current job.");
      return;
    }
    if (!values.current && values.endDate < values.startDate) {
      setError("End date cannot be before the start date.");
      return;
    }

    const payload: WorkExperiencePayload = {
      employer: values.employer.trim(),
      jobTitle: values.jobTitle.trim(),
      startDate: values.startDate,
      endDate: values.current ? null : emptyToNull(values.endDate),
      current: values.current,
      description: emptyToNull(values.description),
    };

    setIsSaving(true);
    try {
      const updated = form.id
        ? await updateWorkExperience(form.id, payload)
        : await addWorkExperience(payload);
      onChanged(updated);
      setForm(null);
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, "Unable to save this work experience."),
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(id: string) {
    setError(null);
    setIsDeleting(true);
    try {
      await deleteWorkExperience(id);
      setDeletingId(null);
      await onReload();
    } catch (deleteError) {
      setError(
        getApiErrorMessage(deleteError, "Unable to delete this work experience."),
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
            <CardTitle>Work experience</CardTitle>
            <CardDescription>
              Roles you have held, including your current one.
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
              <FormField id="workEmployer" label="Employer">
                <Input
                  id="workEmployer"
                  placeholder="Acme Ltd"
                  value={form.values.employer}
                  onChange={(event) =>
                    updateValue("employer", event.target.value)
                  }
                />
              </FormField>

              <FormField id="workJobTitle" label="Job title">
                <Input
                  id="workJobTitle"
                  placeholder="Software Engineer"
                  value={form.values.jobTitle}
                  onChange={(event) =>
                    updateValue("jobTitle", event.target.value)
                  }
                />
              </FormField>

              <FormField id="workStartDate" label="Start date">
                <Input
                  id="workStartDate"
                  type="date"
                  value={form.values.startDate}
                  onChange={(event) =>
                    updateValue("startDate", event.target.value)
                  }
                />
              </FormField>

              <FormField id="workEndDate" label="End date">
                <Input
                  id="workEndDate"
                  type="date"
                  value={form.values.endDate}
                  disabled={form.values.current}
                  onChange={(event) =>
                    updateValue("endDate", event.target.value)
                  }
                />
              </FormField>
            </div>

            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                className="border-input accent-primary size-4 rounded border"
                checked={form.values.current}
                onChange={(event) => updateCurrent(event.target.checked)}
              />
              I currently work here
            </label>

            <FormField id="workDescription" label="Description">
              <Textarea
                id="workDescription"
                placeholder="What you did in this role"
                value={form.values.description}
                onChange={(event) =>
                  updateValue("description", event.target.value)
                }
              />
            </FormField>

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
                  "Save experience"
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {profile.workExperiences.length === 0 && !form ? (
          <p className="text-muted-foreground text-sm">
            No work experience added yet.
          </p>
        ) : null}

        <ul className="space-y-3">
          {profile.workExperiences.map((workExperience) => (
            <li key={workExperience.id} className="rounded-lg border p-4">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="space-y-1">
                  <p className="font-medium">{workExperience.jobTitle}</p>
                  <p className="text-muted-foreground text-sm">
                    {workExperience.employer}
                    {workExperience.current ? " · Current" : ""}
                  </p>
                  <p className="text-muted-foreground text-sm">
                    {formatDateRange(
                      workExperience.startDate,
                      workExperience.current
                        ? null
                        : workExperience.endDate,
                    )}
                  </p>
                  {workExperience.description ? (
                    <p className="text-muted-foreground max-w-prose text-sm">
                      {workExperience.description}
                    </p>
                  ) : null}
                </div>
                <div className="flex gap-1">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => startEdit(workExperience)}
                  >
                    <Pencil className="size-4" />
                    Edit
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => setDeletingId(workExperience.id)}
                  >
                    <Trash2 className="size-4" />
                    Delete
                  </Button>
                </div>
              </div>

              {deletingId === workExperience.id ? (
                <div className="bg-muted/50 mt-3 flex flex-col gap-2 rounded-md p-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="text-sm">Delete this work experience?</p>
                  <div className="flex gap-2">
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(workExperience.id)}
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

function toFormValues(workExperience: WorkExperience): WorkFormValues {
  return {
    employer: workExperience.employer,
    jobTitle: workExperience.jobTitle,
    startDate: workExperience.startDate,
    endDate: workExperience.endDate ?? "",
    current: workExperience.current,
    description: workExperience.description ?? "",
  };
}
