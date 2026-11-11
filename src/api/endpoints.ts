/**
 * Official PROGRES / WebEtu (MESRS) Server Contract
 * Extracted strictly from the attached open-source reference client (github.com/AliAkrem/progres).
 * No endpoints, headers, or parameters are invented.
 */

export class NotConfiguredError extends Error {
  public readonly featureName: string;

  constructor(featureName: string, message?: string) {
    super(
      message ??
        `Endpoint or contract for "${featureName}" is not present in the attached PROGRES reference source code.`
    );
    this.name = 'NotConfiguredError';
    this.featureName = featureName;
    Object.setPrototypeOf(this, NotConfiguredError.prototype);
  }
}

export const PROGRES_BASE_URL = 'https://progres.mesrs.dz/api' as const;
export const QUITTANCE_BASE_URL = 'https://quittance.mesrs.dz/api' as const;

/**
 * Network timeout (25 seconds, within the 20-30s requirement and matching the 30s Dio config in api_client.dart)
 * and 1 automatic retry with exponential backoff.
 */
export const PROGRES_TIMEOUT_MS = 25_000 as const;
export const PROGRES_MAX_RETRIES = 1 as const;
export const PROGRES_INITIAL_RETRY_DELAY_MS = 1_500 as const;

export type NetworkFailureCategory =
  | 'CORS_BLOCKED'
  | 'TIMEOUT'
  | 'DNS_OR_NO_INTERNET'
  | 'HTTP_STATUS'
  | 'INVALID_RESPONSE';

export interface ClassifiedNetworkError {
  readonly category: NetworkFailureCategory;
  readonly userMessage: string;
  readonly previewCorsNotice?: string;
  readonly technicalDetails: {
    readonly categoryCode: '(a) CORS/blocked' | '(b) Timeout' | '(c) DNS/no internet' | '(d) HTTP status' | '(e) Invalid response';
    readonly host: 'progres.mesrs.dz' | 'quittance.mesrs.dz';
    readonly endpointPath: string;
    readonly httpMethod: 'GET' | 'POST';
    readonly httpStatusCode: number | null;
    readonly httpStatusText: string | null;
    readonly timeoutSeconds: number;
    readonly attempts: number;
    readonly diagnosticSummary: string;
  };
}

/**
 * Redacts any UUIDs, tokens, or credentials from an endpoint path or diagnostic string.
 */
export function sanitizeEndpointPath(path: string): string {
  return path
    .replace(/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}/g, '{uuid}')
    .replace(/\b\d{6,}\b/g, '{id}');
}

/**
 * Exact HTTP headers used by ApiClient in lib/core/network/api_client.dart:
 * - Content-Type: 'application/json'
 * - authorization: token (raw token string returned by /authentication/v1/, NOT prefixed with Bearer)
 */
export function buildProgresHeaders(token?: string | null): Record<string, string> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  };
  if (token) {
    headers['authorization'] = token;
  }
  return headers;
}

/**
 * Classifies any browser or native HTTP failure into one of the 5 strict categories:
 * (a) CORS / blocked by browser
 * (b) Timeout (20-30s)
 * (c) DNS / no internet
 * (d) HTTP status code (401/403/404/5xx) with status text
 * (e) Invalid / unreadable response
 * Never includes passwords, tokens, or personal student data.
 */
export function classifyProgresNetworkFailure(params: {
  host: 'progres.mesrs.dz' | 'quittance.mesrs.dz';
  endpointPath: string;
  httpMethod: 'GET' | 'POST';
  attempts: number;
  httpStatusCode?: number | null;
  httpStatusText?: string | null;
  error?: unknown;
  isSchemaOrParseError?: boolean;
}): ClassifiedNetworkError {
  const safePath = sanitizeEndpointPath(params.endpointPath);
  const status = params.httpStatusCode ?? null;
  const statusText = params.httpStatusText || (status ? defaultHttpStatusText(status) : null);

  if (params.isSchemaOrParseError) {
    return {
      category: 'INVALID_RESPONSE',
      userMessage:
        "Couldn't read data from the server – not showing possibly wrong numbers.",
      technicalDetails: {
        categoryCode: '(e) Invalid response',
        host: params.host,
        endpointPath: safePath,
        httpMethod: params.httpMethod,
        httpStatusCode: status,
        httpStatusText: statusText,
        timeoutSeconds: PROGRES_TIMEOUT_MS / 1000,
        attempts: params.attempts,
        diagnosticSummary: 'Server payload did not match verified PROGRES schema or was not valid JSON.',
      },
    };
  }

  if (status !== null) {
    const label = `HTTP ${status} ${statusText ?? ''}`.trim();
    const msg =
      status === 401 || status === 403
        ? `${label} — Invalid credentials or expired session on ${params.host}.`
        : status === 404
        ? `${label} — Endpoint ${safePath} not found on ${params.host}.`
        : `${label} — Official server ${params.host} returned an error.`;
    return {
      category: 'HTTP_STATUS',
      userMessage: msg,
      technicalDetails: {
        categoryCode: '(d) HTTP status',
        host: params.host,
        endpointPath: safePath,
        httpMethod: params.httpMethod,
        httpStatusCode: status,
        httpStatusText: statusText,
        timeoutSeconds: PROGRES_TIMEOUT_MS / 1000,
        attempts: params.attempts,
        diagnosticSummary: label,
      },
    };
  }

  const errName = params.error instanceof Error ? params.error.name : 'NetworkError';
  const errMsg = params.error instanceof Error ? params.error.message : String(params.error ?? '');

  if (errName === 'AbortError' || /timeout|timed out/i.test(errMsg)) {
    return {
      category: 'TIMEOUT',
      userMessage: `Request to ${params.host} timed out after ${PROGRES_TIMEOUT_MS / 1000}s (retried once with exponential backoff).`,
      previewCorsNotice:
        'This preview cannot reach the server; it will work in the installed Android app.',
      technicalDetails: {
        categoryCode: '(b) Timeout',
        host: params.host,
        endpointPath: safePath,
        httpMethod: params.httpMethod,
        httpStatusCode: null,
        httpStatusText: null,
        timeoutSeconds: PROGRES_TIMEOUT_MS / 1000,
        attempts: params.attempts,
        diagnosticSummary: `Timeout after ${PROGRES_TIMEOUT_MS / 1000}s × ${params.attempts} attempt(s)`,
      },
    };
  }

  if (/dns|enotfound|unknownhost|offline|network is unreachable/i.test(errMsg)) {
    return {
      category: 'DNS_OR_NO_INTERNET',
      userMessage: `DNS lookup failed or no internet connection to ${params.host}.`,
      technicalDetails: {
        categoryCode: '(c) DNS/no internet',
        host: params.host,
        endpointPath: safePath,
        httpMethod: params.httpMethod,
        httpStatusCode: null,
        httpStatusText: null,
        timeoutSeconds: PROGRES_TIMEOUT_MS / 1000,
        attempts: params.attempts,
        diagnosticSummary: 'DNS resolution or network connectivity unavailable',
      },
    };
  }

  return {
    category: 'CORS_BLOCKED',
    userMessage:
      'This preview cannot reach the server; it will work in the installed Android app.',
    previewCorsNotice:
      'This preview cannot reach the server; it will work in the installed Android app.',
    technicalDetails: {
      categoryCode: '(a) CORS/blocked',
      host: params.host,
      endpointPath: safePath,
      httpMethod: params.httpMethod,
      httpStatusCode: null,
      httpStatusText: null,
      timeoutSeconds: PROGRES_TIMEOUT_MS / 1000,
      attempts: params.attempts,
      diagnosticSummary: 'Blocked by browser CORS policy or preview sandbox firewall',
    },
  };
}

function defaultHttpStatusText(code: number): string {
  switch (code) {
    case 400:
      return 'Bad Request';
    case 401:
      return 'Unauthorized';
    case 403:
      return 'Forbidden';
    case 404:
      return 'Not Found';
    case 408:
      return 'Request Timeout';
    case 429:
      return 'Too Many Requests';
    case 500:
      return 'Internal Server Error';
    case 502:
      return 'Bad Gateway';
    case 503:
      return 'Service Unavailable';
    case 504:
      return 'Gateway Timeout';
    default:
      return 'HTTP Error';
  }
}

export const ProgresEndpoints = {
  /**
   * POST /authentication/v1/
   * Body: { username: string, password: string }
   * Source: lib/features/auth/data/repositories/auth_repository_impl.dart
   */
  login: () => `/authentication/v1/`,

  /**
   * GET /infos/bac/{uuid}/individu
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  studentBasicInfo: (uuid: string) => `/infos/bac/${encodeURIComponent(uuid)}/individu`,

  /**
   * GET /infos/bac/{uuid}/dias
   * Source: lib/features/enrollment/data/repositories/enrollment_repository_impl.dart
   */
  studentEnrollments: (uuid: string) => `/infos/bac/${encodeURIComponent(uuid)}/dias`,

  /**
   * GET /infos/AnneeAcademiqueEncours
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  currentAcademicYear: () => `/infos/AnneeAcademiqueEncours`,

  /**
   * GET /infos/bac/{uuid}/anneeAcademique/{academicYearId}/dia
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  studentDetailedInfo: (uuid: string, academicYearId: number) =>
    `/infos/bac/${encodeURIComponent(uuid)}/anneeAcademique/${academicYearId}/dia`,

  /**
   * GET /infos/image/{uuid}
   * Returns base64-encoded student photo string.
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  studentProfileImage: (uuid: string) => `/infos/image/${encodeURIComponent(uuid)}`,

  /**
   * GET /infos/logoEtablissement/{etablissementId}
   * Returns base64-encoded institution logo string.
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  institutionLogo: (etablissementId: number) =>
    `/infos/logoEtablissement/${etablissementId}`,

  /**
   * GET /infos/niveau/{niveauId}/periodes
   * Source: lib/features/profile/data/repositories/student_repository_impl.dart
   */
  academicPeriods: (niveauId: number) => `/infos/niveau/${niveauId}/periodes`,

  /**
   * GET /infos/planningSession/dia/{cardId}/noteExamens
   * Source: lib/features/academics/data/repository/academics_repository_impl.dart
   */
  examResults: (cardId: number) =>
    `/infos/planningSession/dia/${cardId}/noteExamens`,

  /**
   * GET /infos/controleContinue/dia/{cardId}/notesCC
   * Source: lib/features/academics/data/repository/academics_repository_impl.dart
   */
  continuousAssessments: (cardId: number) =>
    `/infos/controleContinue/dia/${cardId}/notesCC`,

  /**
   * GET /infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans
   * Source: lib/features/transcript/data/repositories/transcript_repository_impl.dart
   */
  academicTranscripts: (uuid: string, enrollmentId: number) =>
    `/infos/bac/${encodeURIComponent(uuid)}/dias/${enrollmentId}/periode/bilans`,

  /**
   * GET /infos/bac/{uuid}/dia/{enrollmentId}/annuel/bilan
   * Note: Singular "dia" in path, returns a 1-element array of AnnualTranscriptSummary.
   * Source: lib/features/transcript/data/repositories/transcript_repository_impl.dart
   */
  annualTranscriptSummary: (uuid: string, enrollmentId: number) =>
    `/infos/bac/${encodeURIComponent(uuid)}/dia/${enrollmentId}/annuel/bilan`,

  /**
   * GET /infos/offreFormation/{ouvertureOffreFormationId}/niveau/{niveauId}/Coefficients
   * Source: lib/features/subject/data/repositories/subject_repository_impl.dart
   */
  courseCoefficients: (ouvertureOffreFormationId: number, niveauId: number) =>
    `/infos/offreFormation/${ouvertureOffreFormationId}/niveau/${niveauId}/Coefficients`,

  /**
   * GET /infos/dia/{cardId}/groups
   * Source: lib/features/groups/data/repository/group_repository_impl.dart
   */
  studentGroups: (cardId: number) => `/infos/dia/${cardId}/groups`,

  /**
   * GET /infos/seanceEmploi/inscription/{enrollmentId}
   * Weekly timetable / class schedule sessions.
   * Source: lib/features/timeline/data/repositories/timeline_repository_impl.dart
   */
  weeklyTimetable: (enrollmentId: number) =>
    `/infos/seanceEmploi/inscription/${enrollmentId}`,

  /**
   * GET /infos/dettes/{uuid}
   * Academic debts across years.
   * Source: lib/features/debts/data/repositories/debts_repository_impl.dart
   */
  studentDebts: (uuid: string) => `/infos/dettes/${encodeURIComponent(uuid)}`,

  /**
   * GET https://quittance.mesrs.dz/api/{uuid}/qitus
   * Student academic discharge status.
   * Source: lib/features/discharge/data/repository/discharge_repository_impl.dart
   */
  studentDischarge: (uuid: string) => `/${encodeURIComponent(uuid)}/qitus`,

  /**
   * UNVERIFIED IN ATTACHED SOURCE CODE:
   * - Official Transcript PDF file download endpoint (only JSON bilans endpoints exist in source)
   * - Exam Timetable / Room / Seat Schedule endpoint (only exam grades `/infos/planningSession/dia/{cardId}/noteExamens`
   *   and weekly class timetable `/infos/seanceEmploi/inscription/{enrollmentId}` exist in source)
   */
  transcriptPdfDownload: undefined,
  examScheduleTimetable: undefined,
} as const;

export function getTranscriptPdfEndpoint(): never {
  throw new NotConfiguredError(
    'transcriptPdfDownload',
    'Official PDF transcript download endpoint is not present in the attached PROGRES source code; only JSON transcript bilans (/infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans) are verified.'
  );
}

export function getExamScheduleTimetableEndpoint(): never {
  throw new NotConfiguredError(
    'examScheduleTimetable',
    'Dedicated exam date/room schedule endpoint is not present in the attached PROGRES source code; only weekly class schedule (/infos/seanceEmploi/inscription/{enrollmentId}) and exam results (/infos/planningSession/dia/{cardId}/noteExamens) are verified.'
  );
}
