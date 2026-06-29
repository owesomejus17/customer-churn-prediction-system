// Field definitions for the single-prediction form. Drives both the rendered
// inputs and the default values, keeping the form declarative and concise.

const YES_NO = ["Yes", "No"];
const INTERNET_DEP = ["Yes", "No", "No internet service"];
const PHONE_DEP = ["Yes", "No", "No phone service"];

export const FIELD_GROUPS = [
  {
    title: "Account",
    fields: [
      { name: "customerID", label: "Customer ID", type: "text" },
      { name: "tenure", label: "Tenure (months)", type: "number" },
      {
        name: "Contract",
        label: "Contract",
        type: "select",
        options: ["Month-to-month", "One year", "Two year"],
      },
      {
        name: "PaymentMethod",
        label: "Payment Method",
        type: "select",
        options: [
          "Electronic check",
          "Mailed check",
          "Bank transfer (automatic)",
          "Credit card (automatic)",
        ],
      },
      { name: "PaperlessBilling", label: "Paperless Billing", type: "select", options: YES_NO },
    ],
  },
  {
    title: "Charges",
    fields: [
      { name: "MonthlyCharges", label: "Monthly Charges ($)", type: "number", step: "0.01" },
      { name: "TotalCharges", label: "Total Charges ($)", type: "number", step: "0.01" },
    ],
  },
  {
    title: "Demographics",
    fields: [
      { name: "gender", label: "Gender", type: "select", options: ["Female", "Male"] },
      { name: "SeniorCitizen", label: "Senior Citizen", type: "select", options: [
          { value: 0, label: "No" },
          { value: 1, label: "Yes" },
        ] },
      { name: "Partner", label: "Has Partner", type: "select", options: YES_NO },
      { name: "Dependents", label: "Has Dependents", type: "select", options: YES_NO },
    ],
  },
  {
    title: "Services",
    fields: [
      { name: "PhoneService", label: "Phone Service", type: "select", options: YES_NO },
      { name: "MultipleLines", label: "Multiple Lines", type: "select", options: PHONE_DEP },
      {
        name: "InternetService",
        label: "Internet Service",
        type: "select",
        options: ["DSL", "Fiber optic", "No"],
      },
      { name: "OnlineSecurity", label: "Online Security", type: "select", options: INTERNET_DEP },
      { name: "OnlineBackup", label: "Online Backup", type: "select", options: INTERNET_DEP },
      { name: "DeviceProtection", label: "Device Protection", type: "select", options: INTERNET_DEP },
      { name: "TechSupport", label: "Tech Support", type: "select", options: INTERNET_DEP },
      { name: "StreamingTV", label: "Streaming TV", type: "select", options: INTERNET_DEP },
      { name: "StreamingMovies", label: "Streaming Movies", type: "select", options: INTERNET_DEP },
    ],
  },
];

// A realistic high-risk default so the form is immediately demoable.
export const DEFAULT_PROFILE = {
  customerID: "7590-VHVEG",
  gender: "Female",
  SeniorCitizen: 0,
  Partner: "Yes",
  Dependents: "No",
  tenure: 2,
  PhoneService: "Yes",
  MultipleLines: "No",
  InternetService: "Fiber optic",
  OnlineSecurity: "No",
  OnlineBackup: "No",
  DeviceProtection: "No",
  TechSupport: "No",
  StreamingTV: "Yes",
  StreamingMovies: "Yes",
  Contract: "Month-to-month",
  PaperlessBilling: "Yes",
  PaymentMethod: "Electronic check",
  MonthlyCharges: 89.1,
  TotalCharges: 178.2,
};

const NUMERIC_FIELDS = new Set([
  "tenure",
  "MonthlyCharges",
  "TotalCharges",
  "SeniorCitizen",
]);

/** Coerce form string values into the numeric types the backend expects. */
export function normalizeProfile(form) {
  const out = { ...form };
  for (const key of NUMERIC_FIELDS) {
    if (out[key] !== "" && out[key] != null) out[key] = Number(out[key]);
  }
  if (!out.customerID) delete out.customerID;
  return out;
}
