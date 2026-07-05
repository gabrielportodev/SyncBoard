export interface FieldError {
  field: string;
  message: string;
}

export interface ApiError {
  message: string;
  errors?: FieldError[];
}
