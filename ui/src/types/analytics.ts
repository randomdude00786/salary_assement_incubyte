export interface CompensationMetrics {
  mean: number;
  median: number;
  standardDeviation: number;
  min: number;
  max: number;
  p25: number;
  p50: number;
  p75: number;
  p90: number;
}

export interface DepartmentSummary {
  department: string;
  headcount: number;
  meanSalary: number;
  medianSalary: number;
  p25Salary: number;
  p75Salary: number;
  totalPayroll: number;
}

export interface CompensationSummary {
  targetCurrency: string;
  totalHeadcount: number;
  totalPayroll: number;
  metrics: CompensationMetrics;
  departmentBreakdown: DepartmentSummary[];
}

export type CompensationSummaryResponse = CompensationSummary;
