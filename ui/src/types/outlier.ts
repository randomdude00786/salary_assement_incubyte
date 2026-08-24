export type AnomalyType = 'UPPER_OUTLIER' | 'LOWER_OUTLIER';
export type OutlierMethod = 'IQR' | 'Z_SCORE';

export interface OutlierItem {
  id: number;
  name: string;
  email: string;
  department: string;
  country: string;
  role: string;
  rawSalary: number;
  currency: string;
  normalizedSalary: number;
  departmentMedian: number;
  departmentLowerFence: number;
  departmentUpperFence: number;
  anomalyType: AnomalyType;
  severityScore: number;
  reason: string;
}

export interface OutlierReport {
  detectionMethod: OutlierMethod;
  multiplierThreshold: number;
  targetCurrency: string;
  totalOutliersDetected: number;
  outliers: OutlierItem[];
}

export type OutlierReportResponse = OutlierReport;
