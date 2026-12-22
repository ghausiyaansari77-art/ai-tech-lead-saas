import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend
} from 'recharts';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8085').replace(/\/$/, '');

const SUPPORTED_LANGUAGES = [
  { value: 'java', label: 'Java' },
  { value: 'python', label: 'Python' },
  { value: 'javascript', label: 'JavaScript' },
  { value: 'typescript', label: 'TypeScript' },
  { value: 'c', label: 'C' },
  { value: 'c++', label: 'C++' },
  { value: 'go', label: 'Go' },
  { value: 'kotlin', label: 'Kotlin' },
  { value: 'c#', label: 'C#' },
  { value: 'php', label: 'PHP' }
];

const LANGUAGE_STARTERS = {
  java: '// Write your Java implementation here...\n',
  python: '# Write your Python implementation here...\n',
  javascript: '// Write your JavaScript implementation here...\n',
  typescript: '// Write your TypeScript implementation here...\n',
  c: '// Write your C implementation here...\n',
  'c++': '// Write your C++ implementation here...\n',
  go: '// Write your Go implementation here...\n',
  kotlin: '// Write your Kotlin implementation here...\n',
  'c#': '// Write your C# implementation here...\n',
  php: '<?php\n// Write your PHP implementation here...\n'
};

const DEFAULT_CODE = LANGUAGE_STARTERS.java;

const authFetch = (url, options = {}) => {
  let savedUser = {};

  try {
    savedUser = JSON.parse(localStorage.getItem('auth_user') || '{}');
  } catch {
    localStorage.removeItem('auth_user');
  }

  const headers = new Headers(options.headers || {});

  if (savedUser.token) {
    headers.set('Authorization', `Bearer ${savedUser.token}`);
  }

  return fetch(url, { ...options, headers });
};

const getId = (item) => String(item?.id ?? item?._id ?? '');

const getComplexity = (item) =>
  item?.calculatedComplexity || 'Not measured';

const getScore = (item) => {
  const score = Number(item?.score);
  return Number.isFinite(score) ? Math.max(0, Math.min(100, score)) : null;
};

const formatDate = (value) => {
  if (!value) return 'Date unavailable';

  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : date.toLocaleString();
};

async function readResponse(response) {
  let data = null;

  try {
    data = await response.json();
  } catch {
    data = null;
  }

  const requestPath = response.url || '';

  const isAuthRequest =
    requestPath.includes('/api/auth/login') ||
    requestPath.includes('/api/auth/signup');

  if (response.status === 401) {
    if (isAuthRequest) {
      throw new Error(
        'Invalid email or password.'
      );
    }

    throw new Error(
      'Your session has expired. Please log in again.'
    );
  }

  if (response.status === 403) {
    throw new Error(
      '403 Forbidden: You do not have permission to access this resource.'
    );
  }

  if (response.status === 429) {
    throw new Error(
      'Too many requests. Please try again later.'
    );
  }

  if (!response.ok) {
    throw new Error(
      data?.message ||
      data?.error ||
      `Request failed with status ${response.status}.`
    );
  }

  return data;
}

function ScoreCard({ title, value, description, highlight = false }) {
  const validScore =
    value !== null &&
    value !== undefined &&
    value !== '' &&
    Number.isFinite(Number(value)) &&
    Number(value) >= 0 &&
    Number(value) <= 100;

  const score = validScore ? Number(value) : null;

  return (
    <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
      <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
        {title}
      </p>

      <p
        className={`mt-3 text-3xl font-black ${
          highlight ? 'text-amber-400' : 'text-slate-200'
        }`}
      >
        {score === null ? 'N/A' : score}
        {score !== null && (
          <span className="ml-1 text-sm font-medium text-slate-600">
            /100
          </span>
        )}
      </p>

      {score !== null && (
        <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-slate-800">
          <div
            className={`h-full rounded-full ${
              highlight ? 'bg-amber-400' : 'bg-sky-500'
            }`}
            style={{ width: `${Math.max(0, Math.min(100, score))}%` }}
          />
        </div>
      )}

      {description && (
        <p className="mt-2 text-[10px] leading-relaxed text-slate-600">
          {description}
        </p>
      )}
    </div>
  );
}

function App() {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('auth_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      localStorage.removeItem('auth_user');
      return null;
    }
  });

  const [authMode, setAuthMode] = useState('login');
  const [authForm, setAuthForm] = useState({
    email: '',
    password: '',
    fullName: ''
  });
  const [authError, setAuthError] = useState('');
  const [authLoading, setAuthLoading] = useState(false);

  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [newProjectName, setNewProjectName] = useState('');
  const [showNewProject, setShowNewProject] = useState(false);
  const [projectLoading, setProjectLoading] = useState(false);

  const [githubStatus, setGithubStatus] = useState({ connected: false, username: '' });
  const [githubRepositories, setGithubRepositories] = useState([]);
  const [selectedRepository, setSelectedRepository] = useState('');
  const [githubLoading, setGithubLoading] = useState(false);
  const [githubReviewLoading, setGithubReviewLoading] = useState(false);
  const [repositoryReview, setRepositoryReview] = useState(null);

  const [activeTab, setActiveTab] = useState('editor');
  const [language, setLanguage] = useState('java');
  const [code, setCode] = useState(DEFAULT_CODE);
  const [inputData, setInputData] = useState('');

  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [history, setHistory] = useState([]);
  const [errorMessage, setErrorMessage] = useState('');
  const [noticeMessage, setNoticeMessage] = useState('');

  const handleSessionError = useCallback((message) => {
    if (message?.toLowerCase().includes('session has expired')) {
      localStorage.removeItem('auth_user');
      setUser(null);
      setResult(null);
      setHistory([]);
      setProjects([]);
      setSelectedProjectId('');
    }
  }, []);

  const fetchProjects = useCallback(async () => {
    if (!user?.id) return;

    try {
      const response = await authFetch(
        `${API_BASE_URL}/api/projects/user/${encodeURIComponent(user.id)}`
      );

      const data = await readResponse(response);
      const list = Array.isArray(data) ? data : [];

      setProjects(list);

      setSelectedProjectId((current) => {
        if (current && list.some((project) => getId(project) === current)) {
          return current;
        }

        return list.length > 0 ? getId(list[0]) : '';
      });
    } catch (error) {
      console.error('Project fetch failed:', error);
      setErrorMessage(error.message || 'Unable to load projects.');
      handleSessionError(error.message);
    }
  }, [user?.id, handleSessionError]);

  const fetchHistory = useCallback(async () => {
    if (!user?.id) return;

    try {
      const response = await authFetch(`${API_BASE_URL}/api/reviews/history`);
      const data = await readResponse(response);

      setHistory(Array.isArray(data) ? data : []);
    } catch (error) {
      console.error('Review history fetch failed:', error);
      setErrorMessage(error.message || 'Unable to load review history.');
      handleSessionError(error.message);
    }
  }, [user?.id, handleSessionError]);

  const fetchGitHubData = useCallback(async () => {
    if (!user?.token) return;

    try {
      const statusResponse = await authFetch(`${API_BASE_URL}/api/github/status`);
      const status = await readResponse(statusResponse);
      setGithubStatus({
        connected: Boolean(status?.connected),
        username: status?.username || ''
      });

      if (status?.connected) {
        const repositoriesResponse = await authFetch(
          `${API_BASE_URL}/api/github/repositories`
        );
        const repositories = await readResponse(repositoriesResponse);
        const list = Array.isArray(repositories) ? repositories : [];
        setGithubRepositories(list);
        setSelectedRepository((current) =>
          current && list.some((repo) => repo.full_name === current)
            ? current
            : (list[0]?.full_name || '')
        );
      } else {
        setGithubRepositories([]);
        setSelectedRepository('');
      }
    } catch (error) {
      console.error('GitHub status fetch failed:', error);
      setGithubStatus({ connected: false, username: '' });
      setGithubRepositories([]);
      if (!error.message?.includes('403')) {
        setErrorMessage(error.message || 'Unable to load GitHub connection status.');
      }
      handleSessionError(error.message);
    }
  }, [user?.token, handleSessionError]);

  useEffect(() => {
    if (!user?.id || !user?.token) return;

    fetchProjects();
    fetchHistory();
    fetchGitHubData();
  }, [user?.id, user?.token, fetchProjects, fetchHistory, fetchGitHubData]);

  useEffect(() => {
    if (!user?.token) return;

    const params = new URLSearchParams(window.location.search);
    const githubResult = params.get('github');


    if (githubResult === 'connected') {
      setNoticeMessage('GitHub account connected successfully.');
      fetchGitHubData();
      window.history.replaceState({}, document.title, window.location.pathname);
    } else if (githubResult) {
      setErrorMessage(`GitHub connection failed: ${githubResult.replaceAll('_', ' ')}.`);
      window.history.replaceState({}, document.title, window.location.pathname);
    }
  }, [user?.token, fetchGitHubData]);

  const handleGitHubConnect = async () => {
    setGithubLoading(true);
    setErrorMessage('');

    try {
      const response = await authFetch(`${API_BASE_URL}/api/github/connect-url`);
      const data = await readResponse(response);

      if (!data?.authorizationUrl) {
        throw new Error('GitHub authorization URL was not returned by the server.');
      }

      window.location.href = data.authorizationUrl;
    } catch (error) {
  setErrorMessage(
    error.message || 'Unable to start GitHub connection.'
  );
  handleSessionError(error.message);
} finally {
  setGithubLoading(false);
}
  };
    const handleGitHubDisconnect = async () => {
    setGithubLoading(true);

    try {
      const response = await authFetch(`${API_BASE_URL}/api/github/disconnect`, {
        method: 'DELETE'
      });

      await readResponse(response);

      setGithubStatus({ connected: false, username: '' });
      setGithubRepositories([]);
      setSelectedRepository('');
      setRepositoryReview(null);
      setNoticeMessage('GitHub account disconnected.');
    } catch (error) {
      setErrorMessage(error.message || 'Unable to disconnect GitHub.');
      handleSessionError(error.message);
    } finally {
      setGithubLoading(false);
    }
  };

  const handleGitHubReview = async () => {
    if (!selectedRepository) {
      setErrorMessage('Select a GitHub repository first.');
      return;
    }

    const [owner, repo] = selectedRepository.split('/');

    if (!owner || !repo) {
      setErrorMessage('The selected GitHub repository is invalid.');
      return;
    }

    setGithubReviewLoading(true);
    setErrorMessage('');
    setNoticeMessage('');
    setResult(null);
    setRepositoryReview(null);

    try {
      const response = await authFetch(
        `${API_BASE_URL}/api/github/repositories/${encodeURIComponent(owner)}/${encodeURIComponent(repo)}/review`,
        { method: 'POST' }
      );

      const data = await readResponse(response);

const fileReviews = Array.isArray(data?.fileReviews)
  ? data.fileReviews
  : [];

const successfulFiles = fileReviews.filter(
  (item) => item?.review && item.status === 'REVIEWED'
);

setRepositoryReview(data);

const review = successfulFiles[0]?.review || data?.review;

if (review && typeof review === 'object') {
  setResult(review);
}

setNoticeMessage(
  `Repository review completed: ${
    data?.successfulReviews ?? successfulFiles.length
  } successful, ${
    data?.failedReviews ?? 0
  } failed, ${
    data?.filesProcessed ?? fileReviews.length
  } files processed.`
);

setActiveTab('editor');

await fetchHistory();
    } catch (error) {
      setErrorMessage(error.message || 'GitHub repository review failed.');
      handleSessionError(error.message);
    } finally {
      setGithubReviewLoading(false);
    }
  };

  const handleAuthChange = (event) => {
    const { name, value } = event.target;

    setAuthForm((current) => ({ ...current, [name]: value }));
    setAuthError('');
  };

  const handleAuthSubmit = async (event) => {
    event.preventDefault();
    setAuthError('');
    setAuthLoading(true);

    try {
      const endpoint =
        authMode === 'login'
          ? `${API_BASE_URL}/api/auth/login`
          : `${API_BASE_URL}/api/auth/signup`;

      const payload =
        authMode === 'login'
          ? {
              email: authForm.email.trim(),
              password: authForm.password
            }
          : {
              email: authForm.email.trim(),
              password: authForm.password,
              fullName: authForm.fullName.trim()
            };

      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      const data = await readResponse(response);

      if (authMode === 'signup') {
        setAuthMode('login');
        setAuthForm({
          email: authForm.email,
          password: '',
          fullName: ''
        });
        setNoticeMessage('Account created. Please log in.');
        return;
      }

      const loggedInUser = data?.user || data?.data || data;

      if (!loggedInUser?.id || !loggedInUser?.token) {
        throw new Error(
          'The server response is missing the user ID or JWT token.'
        );
      }

      localStorage.setItem('auth_user', JSON.stringify(loggedInUser));
      setUser(loggedInUser);
      setAuthForm({ email: '', password: '', fullName: '' });
      setErrorMessage('');
      setNoticeMessage('');
    } catch (error) {
      setAuthError(error.message || 'Unable to authenticate.');
    } finally {
      setAuthLoading(false);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('auth_user');

    setUser(null);
    setProjects([]);
    setSelectedProjectId('');
    setHistory([]);
    setGithubStatus({ connected: false, username: '' });
    setGithubRepositories([]);
    setSelectedRepository('');
    setResult(null);
    setRepositoryReview(null);
    setErrorMessage('');
    setNoticeMessage('');
    setLanguage('java');
    setCode(DEFAULT_CODE);
    setInputData('');
    setActiveTab('editor');
  };

  const handleCreateProject = async (event) => {
    event.preventDefault();
    const trimmedName = newProjectName.trim();

    if (!trimmedName) {
      setErrorMessage('Enter a project name first.');
      return;
    }

    setProjectLoading(true);
    setErrorMessage('');

    try {
      const response = await authFetch(`${API_BASE_URL}/api/projects/create`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          projectName: trimmedName,
          description: 'Developer workspace'
        })
      });

      const data = await readResponse(response);

      setNewProjectName('');
      setShowNewProject(false);

      await fetchProjects();

      if (getId(data)) {
        setSelectedProjectId(getId(data));
      }

      setNoticeMessage('Project created successfully.');
    } catch (error) {
      setErrorMessage(error.message || 'Unable to create the project.');
      handleSessionError(error.message);
    } finally {
      setProjectLoading(false);
    }
  };

  const handleAnalyze = async () => {
    if (!user?.id) {
      setErrorMessage('Please log in before submitting a review.');
      return;
    }

    if (!code.trim()) {
      setErrorMessage('Enter some source code before analysis.');
      return;
    }

    if (new TextEncoder().encode(code).length > 64 * 1024) {
      setErrorMessage('Code is too large. Maximum allowed size is 64 KB.');
      return;
    }

    if (new TextEncoder().encode(inputData).length > 16 * 1024) {
      setErrorMessage('Input data is too large. Maximum allowed size is 16 KB.');
      return;
    }

    setErrorMessage('');
    setNoticeMessage('');
    setLoading(true);
    setResult(null);

    try {
      const response = await authFetch(`${API_BASE_URL}/api/reviews/analyze`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          language,
          code,
          inputData,
          projectId: selectedProjectId || null
        })
      });

      const data = await readResponse(response);

      setResult(data);
      setNoticeMessage(
        'Review completed. Platform scores are shown separately from AI feedback.'
      );

      await fetchHistory();
    } catch (error) {
      setErrorMessage(error.message || 'Unable to analyze the submitted code.');
      handleSessionError(error.message);
    } finally {
      setLoading(false);
    }
  };

    const handleDownloadReport = async (reviewObj) => {
    const revId = getId(reviewObj);
    if (!revId) return;
    try {
      const response = await authFetch(`${API_BASE_URL}/api/reviews/${encodeURIComponent(revId)}/report`);
      if (!response.ok) throw new Error('Unable to download quality report.');
      const markdown = await response.text();
      const blob = new Blob([markdown], { type: 'text/markdown;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `ai-tech-lead-report-${revId}.md`;
      link.click();
      URL.revokeObjectURL(url);
      setNoticeMessage('Code quality audit report (.md) downloaded!');
    } catch (err) {
      setErrorMessage(err.message || 'Report download failed.');
    }
  };


  const filteredHistory = useMemo(() => {
    return history.filter((item) => {
      if (!selectedProjectId) return true;

      return String(item?.projectId || '') === selectedProjectId;
    });
  }, [history, selectedProjectId]);

  const chartData = useMemo(() => {
    return filteredHistory
      .slice()
      .reverse()
      .map((item, index) => ({
        name: `Review ${index + 1}`,
        score: getScore(item)
      }))
      .filter((item) => item.score !== null);
  }, [filteredHistory]);

  const currentProjectName =
    projects.find((project) => getId(project) === selectedProjectId)?.projectName ||
    projects.find((project) => getId(project) === selectedProjectId)?.name ||
    'All Projects';

  const aiFeedback = result?.aiFeedback || result?.feedback || '';
  const currentScore = getScore(result);

  const executionStatus = String(
  result?.runtimeStatus ||
  result?.executionMetrics?.runtimeStatus ||
  result?.executionStage ||
  (
    result?.compilationSuccess === true ||
    result?.success === true ||
    result?.executionMetrics?.success === true
      ? 'PASSED'
      : result?.compilationSuccess === false ||
        result?.success === false ||
        result?.executionMetrics?.success === false
        ? 'FAILED'
        : 'UNKNOWN'
  )
).toUpperCase();

const executionPassed = [
  'PASSED',
  'SUCCESS',
  'SUCCESSFUL',
  'COMPLETED'
].includes(executionStatus);
const executionSkipped = executionStatus === 'NOT_EXECUTED';

const executionDuration =
  result?.runtimeDurationMs ??
  result?.executionDurationMs ??
  result?.executionMetrics?.executionDurationMs ??
  null;

  if (!user) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-950 p-6 text-white">
        <div className="w-full max-w-md">
          <div className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl">
            <div className="p-8">
              <div className="mb-8 flex items-center gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-500 font-black text-slate-950">
                  AI
                </div>

                <div>
                  <h1 className="text-xl font-bold">AI Tech Lead</h1>
                  <p className="text-[10px] uppercase tracking-[0.2em] text-slate-500">
                    Code Intelligence Platform
                  </p>
                </div>
              </div>

              <p className="mb-6 text-sm leading-relaxed text-slate-400">
                Review your implementation, inspect platform metrics and get AI-generated engineering recommendations.
              </p>

              <div className="mb-6 flex rounded-xl border border-slate-800 bg-slate-950 p-1">
                {['login', 'signup'].map((mode) => (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => {
                      setAuthMode(mode);
                      setAuthError('');
                    }}
                    className={`flex-1 rounded-lg py-2 text-xs font-bold uppercase tracking-wider ${
                      authMode === mode
                        ? 'bg-amber-500 text-slate-950'
                        : 'text-slate-500 hover:text-white'
                    }`}
                  >
                    {mode}
                  </button>
                ))}
              </div>

              <form onSubmit={handleAuthSubmit} className="space-y-4">
                {authMode === 'signup' && (
                  <div>
                    <label className="mb-2 block text-xs font-bold text-slate-400">
                      Full name
                    </label>
                    <input
                      name="fullName"
                      value={authForm.fullName}
                      onChange={handleAuthChange}
                      required
                      autoComplete="name"
                      placeholder="Your name"
                      className="w-full rounded-lg border border-slate-800 bg-slate-950 px-4 py-3 text-sm text-white outline-none focus:border-amber-500"
                    />
                  </div>
                )}

                <div>
                  <label className="mb-2 block text-xs font-bold text-slate-400">
                    Email address
                  </label>
                  <input
                    name="email"
                    type="email"
                    value={authForm.email}
                    onChange={handleAuthChange}
                    required
                    autoComplete="email"
                    placeholder="you@example.com"
                    className="w-full rounded-lg border border-slate-800 bg-slate-950 px-4 py-3 text-sm text-white outline-none focus:border-amber-500"
                  />
                </div>

                <div>
                  <label className="mb-2 block text-xs font-bold text-slate-400">
                    Password
                  </label>
                  <input
                    name="password"
                    type="password"
                    value={authForm.password}
                    onChange={handleAuthChange}
                    required
                    autoComplete={
                      authMode === 'login' ? 'current-password' : 'new-password'
                    }
                    placeholder="Enter your password"
                    className="w-full rounded-lg border border-slate-800 bg-slate-950 px-4 py-3 text-sm text-white outline-none focus:border-amber-500"
                  />
                </div>

                {authError && (
                  <div className="rounded-lg border border-red-900 bg-red-950/40 p-3 text-xs text-red-300">
                    {authError}
                  </div>
                )}

                <button
                  type="submit"
                  disabled={authLoading}
                  className="w-full rounded-lg bg-amber-500 py-3 text-xs font-black uppercase tracking-wider text-slate-950 transition hover:bg-amber-400 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {authLoading
                    ? 'Please wait...'
                    : authMode === 'login'
                      ? 'Sign in'
                      : 'Create account'}
                </button>
              </form>
            </div>
          </div>

          <p className="mt-5 text-center text-[10px] text-slate-600">
            AI Tech Lead · Engineering Intelligence
          </p>
        </div>
      </div>
    );
  }
    return (
    <div className="min-h-screen bg-slate-950 text-slate-200">
      <header className="sticky top-0 z-30 border-b border-slate-800 bg-slate-950/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-500 font-black text-slate-950">
              AI
            </div>
            <div>
              <h1 className="text-lg font-black tracking-tight text-white">
                AI TECH LEAD
              </h1>
              <p className="text-[9px] font-bold uppercase tracking-[0.2em] text-slate-600">
                Engineering Intelligence
              </p>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <div className="hidden text-right sm:block">
              <p className="text-xs font-bold text-slate-200">
                {user.fullName || user.name || user.email}
              </p>
              <p className="text-[10px] text-slate-500">{user.email}</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg border border-slate-800 px-3 py-2 text-[10px] font-bold uppercase tracking-wider text-slate-400 transition hover:border-red-800 hover:text-red-400"
            >
              Logout
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-6 py-8">
        <div className="mb-8 flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <p className="mb-2 text-[10px] font-black uppercase tracking-[0.25em] text-amber-500">
              Developer Workspace
            </p>
            <h2 className="text-3xl font-black tracking-tight text-white">
              Code Review Dashboard
            </h2>
            <p className="mt-2 text-xs text-slate-500">
              Analyze code quality, track engineering metrics and review GitHub repositories.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <select
              value={selectedProjectId}
              onChange={(event) => setSelectedProjectId(event.target.value)}
              className="rounded-xl border border-slate-800 bg-slate-900 px-4 py-3 text-xs text-slate-300 outline-none focus:border-amber-500"
              aria-label="Filter by project"
            >
              <option value="">All Projects</option>
              {projects.map((project) => (
                <option key={getId(project)} value={getId(project)}>
                  {project.projectName || project.name || 'Untitled Project'}
                </option>
              ))}
            </select>
          </div>
        </div>

        <section className="mb-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
            <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
              Total Projects
            </p>
            <p className="mt-3 text-3xl font-black text-white">{projects.length}</p>
          </div>

          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
            <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
              Total Reviews
            </p>
            <p className="mt-3 text-3xl font-black text-white">{history.length}</p>
          </div>

          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
            <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
              Average Score
            </p>
            <p className="mt-3 text-3xl font-black text-amber-400">
              {chartData.length
                ? Math.round(
                    chartData.reduce((sum, item) => sum + item.score, 0) /
                      chartData.length
                  )
                : '—'}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
            <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
              GitHub Status
            </p>
            <p className={`mt-3 text-sm font-black ${githubStatus.connected ? 'text-emerald-400' : 'text-slate-400'}`}>
              {githubStatus.connected ? 'Connected' : 'Not Connected'}
            </p>
          </div>
        </section>

        <section className="mb-5 rounded-2xl border border-slate-800 bg-slate-900 p-5">
          <div className="mb-4 flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
            <div>
              <h3 className="text-sm font-black text-white">Project Management</h3>
              <p className="mt-1 text-[10px] text-slate-500">
                Create and organize your code review projects.
              </p>
            </div>
          </div>

          <form onSubmit={handleCreateProject} className="flex flex-col gap-3 sm:flex-row">
            <input
              type="text"
              name="projectName"
              value={newProjectName}
              onChange={(event) => setNewProjectName(event.target.value)}
              placeholder="Enter project name"
              required
              className="min-w-0 flex-1 rounded-xl border border-slate-800 bg-slate-950 px-4 py-3 text-xs text-white outline-none focus:border-amber-500"
            />

            <button
              type="submit"
              disabled={projectLoading}
              className="rounded-xl bg-slate-100 px-5 py-3 text-[10px] font-black uppercase tracking-wider text-slate-950 transition hover:bg-white disabled:opacity-50"
            >
              {projectLoading ? 'Creating...' : 'Create Project'}
            </button>
          </form>

          {projects.length > 0 && (
            <div className="mt-4 flex flex-wrap gap-2">
              {projects.map((project) => (
                <button
                  key={getId(project)}
                  type="button"
                  onClick={() => setSelectedProjectId(getId(project))}
                  className={`rounded-lg border px-3 py-2 text-[10px] font-bold transition ${
                    selectedProjectId === getId(project)
                      ? 'border-amber-500 bg-amber-500/10 text-amber-400'
                      : 'border-slate-800 bg-slate-950 text-slate-400 hover:border-slate-600'
                  }`}
                >
                  {project.projectName || project.name || 'Untitled Project'}
                </button>
              ))}
            </div>
          )}
        </section>

        <section className="mb-5 rounded-2xl border border-slate-800 bg-slate-900 p-4">
          <div className="flex flex-col justify-between gap-3 lg:flex-row lg:items-center">
            <div>
              <p className="text-[9px] font-bold uppercase tracking-[0.2em] text-slate-600">
                GitHub Integration
              </p>
              <p className="mt-1 text-xs font-bold text-slate-200">
                {githubStatus.connected
                  ? `Connected as ${githubStatus.username || 'GitHub user'}`
                  : 'Connect GitHub to review repositories'}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {githubStatus.connected ? (
                <>
                  <select
                    value={selectedRepository}
                    onChange={(event) => setSelectedRepository(event.target.value)}
                    className="min-w-[220px] rounded-xl border border-slate-800 bg-slate-950 px-3 py-2.5 text-xs text-slate-300 outline-none focus:border-amber-500"
                    aria-label="Select GitHub repository"
                  >
                    <option value="">Select repository</option>
                    {githubRepositories.map((repository) => (
                      <option key={repository.id || repository.full_name} value={repository.full_name}>
                        {repository.full_name}
                        {repository.private ? ' · Private' : ''}
                      </option>
                    ))}
                  </select>

                  <button
                    type="button"
                    onClick={handleGitHubReview}
                    disabled={githubReviewLoading || !selectedRepository}
                    className="rounded-xl bg-amber-500 px-4 py-2.5 text-[10px] font-black uppercase tracking-wider text-slate-950 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {githubReviewLoading ? 'Reviewing Repository...' : 'Review Repository'}
                  </button>

                  <button
                    type="button"
                    onClick={handleGitHubDisconnect}
                    disabled={githubLoading}
                    className="rounded-xl border border-slate-700 px-3 py-2.5 text-[10px] font-bold uppercase tracking-wider text-slate-400 hover:text-red-400 disabled:opacity-50"
                  >
                    Disconnect
                  </button>
                </>
              ) : (
                <button
                  type="button"
                  onClick={handleGitHubConnect}
                  disabled={githubLoading}
                  className="rounded-xl bg-slate-100 px-4 py-2.5 text-[10px] font-black uppercase tracking-wider text-slate-950 hover:bg-white disabled:opacity-50"
                >
                  {githubLoading ? 'Connecting...' : 'Connect GitHub'}
                </button>
              )}
            </div>
          </div>

          {githubStatus.connected && githubRepositories.length === 0 && (
            <p className="mt-3 text-[10px] text-slate-500">
              No repositories were returned. Check the GitHub app permissions and repository access.
            </p>
          )}
        </section>
           {repositoryReview && (
  <section className="mb-5 min-w-0 rounded-2xl border border-slate-800 bg-slate-900 p-5">

    <h3 className="text-sm font-black text-white">
      GitHub Repository Analysis
    </h3>

    <p className="mt-2 break-all text-xs text-amber-400">
      {repositoryReview.repository}
    </p>

    <p className="mt-1 text-xs text-slate-500">
      Branch: {repositoryReview.branch || 'Unknown'}
    </p>

    <div className="my-5 grid grid-cols-1 gap-3 sm:grid-cols-3">

      <div className="rounded-xl bg-slate-950 p-4">
        <p className="text-xs text-slate-500">
          Files Processed
        </p>
        <p className="mt-2 text-2xl font-black text-white">
          {repositoryReview.filesProcessed ?? 0}
        </p>
      </div>

      <div className="rounded-xl bg-slate-950 p-4">
        <p className="text-xs text-slate-500">
          Successful Reviews
        </p>
        <p className="mt-2 text-2xl font-black text-emerald-400">
          {repositoryReview.successfulReviews ?? 0}
        </p>
      </div>

      <div className="rounded-xl bg-slate-950 p-4">
        <p className="text-xs text-slate-500">
          Failed Reviews
        </p>
        <p className="mt-2 text-2xl font-black text-red-400">
          {repositoryReview.failedReviews ?? 0}
        </p>
      </div>

    </div>

    <div className="space-y-3">

      {(repositoryReview.fileReviews || []).map((item, index) => (
        <div
          key={`${item.file}-${index}`}
          className="rounded-xl border border-slate-800 bg-slate-950 p-4"
        >

          <div className="flex flex-wrap items-center justify-between gap-3">

            <div className="min-w-0">

              <p className="break-all text-xs font-bold text-white">
                {item.file}
              </p>

              <p className="mt-1 text-xs text-slate-500">
                {item.language || 'Unknown'}
              </p>

            </div>

            <span
              className={`text-xs font-bold ${
                item.status === 'REVIEWED'
                  ? 'text-emerald-400'
                  : 'text-red-400'
              }`}
            >
              {item.status || 'UNKNOWN'}
            </span>

          </div>

          {item.review && (
            <div className="mt-3 flex flex-wrap items-center justify-between gap-3">

              <p className="text-xs text-slate-400">
    {item.review.executionStage === 'NOT_EXECUTED'
        ? 'Static Quality Score:'
        : 'Platform Score:'}

    <span className="ml-2 font-black text-amber-400">
        {item.review.score != null
            ? `${item.review.score}/100`
            : 'N/A'}
    </span>
</p>

              <button
                type="button"
                onClick={() => {
                  setResult(item.review);
                  setActiveTab('editor');

                  requestAnimationFrame(() => {
                    document
                      .getElementById('analysis-results')
                      ?.scrollIntoView({
                        behavior: 'smooth'
                      });
                  });
                }}
                className="rounded-lg bg-amber-500 px-3 py-2 text-xs font-bold text-slate-950 hover:bg-amber-400"
              >
                View Full Analysis
              </button>

            </div>
          )}

        </div>
      ))}

    </div>

  </section>
)}
        {errorMessage && (
          <div role="alert" className="mb-5 rounded-xl border border-red-900 bg-red-950/30 p-4 text-xs text-red-300">
            {errorMessage}
          </div>
        )}

        {noticeMessage && (
          <div role="status" className="mb-5 rounded-xl border border-emerald-900 bg-emerald-950/30 p-4 text-xs text-emerald-300">
            {noticeMessage}
          </div>
        )}

        {authError && (
          <div role="alert" className="mb-5 rounded-xl border border-red-900 bg-red-950/30 p-4 text-xs text-red-300">
            {authError}
          </div>
        )}
                <section className="mb-6 grid gap-5 lg:grid-cols-3">
          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5 lg:col-span-2">
            <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h3 className="text-sm font-black text-white">Review Performance</h3>
                <p className="mt-1 text-[10px] text-slate-500">
                  Code quality score across your reviews.
                </p>
              </div>
              <span className="rounded-lg border border-slate-800 px-3 py-1.5 text-[9px] font-bold uppercase tracking-wider text-slate-500">
                {currentProjectName}
              </span>
            </div>

            {chartData.length > 0 ? (
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={chartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                    <XAxis
                      dataKey="name"
                      stroke="#64748b"
                      tick={{ fontSize: 10 }}
                    />
                    <YAxis
                      domain={[0, 100]}
                      stroke="#64748b"
                      tick={{ fontSize: 10 }}
                    />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#0f172a',
                        border: '1px solid #334155',
                        borderRadius: '10px',
                        fontSize: '11px'
                      }}
                    />
                    <Legend wrapperStyle={{ fontSize: '10px' }} />
                    <Line
                      type="monotone"
                      dataKey="score"
                      name="Quality Score"
                      stroke="#f59e0b"
                      strokeWidth={3}
                      dot={{ r: 4, fill: '#f59e0b' }}
                      activeDot={{ r: 6 }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            ) : (
              <div className="flex h-64 items-center justify-center rounded-xl border border-dashed border-slate-800 text-center">
                <div>
                  <p className="text-sm font-bold text-slate-400">No review data yet</p>
                  <p className="mt-2 text-[10px] text-slate-600">
                    Run your first code review to see performance trends.
                  </p>
                </div>
              </div>
            )}
          </div>

          <div className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
            <h3 className="mb-1 text-sm font-black text-white">Workspace Summary</h3>
            <p className="mb-5 text-[10px] text-slate-500">
              Your current engineering activity.
            </p>

            <div className="space-y-4">
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <span className="text-xs text-slate-500">Projects</span>
                <span className="text-sm font-black text-white">{projects.length}</span>
              </div>
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <span className="text-xs text-slate-500">Reviews</span>
                <span className="text-sm font-black text-white">{history.length}</span>
              </div>
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <span className="text-xs text-slate-500">Languages supported</span>
                <span className="text-sm font-black text-amber-400">
                  {SUPPORTED_LANGUAGES.length}
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-xs text-slate-500">GitHub</span>
                <span className={`text-xs font-bold ${githubStatus.connected ? 'text-emerald-400' : 'text-slate-500'}`}>
                  {githubStatus.connected ? 'Connected' : 'Disconnected'}
                </span>
              </div>
            </div>
          </div>
        </section>

        <section className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 p-5">
            <div>
              <h3 className="text-sm font-black text-white">Code Intelligence</h3>
              <p className="mt-1 text-[10px] text-slate-500">
                Submit source code for execution and AI review.
              </p>
            </div>

            <div className="flex flex-wrap gap-2">
              {[
                { id: 'editor', label: 'Code Editor' },
                { id: 'history', label: 'Review History' }
              ].map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveTab(tab.id)}
                  className={`rounded-lg px-4 py-2 text-[10px] font-bold uppercase tracking-wider transition ${
                    activeTab === tab.id
                      ? 'bg-amber-500 text-slate-950'
                      : 'border border-slate-800 text-slate-500 hover:text-white'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          </div>

          {activeTab === 'editor' && (
            <div className="grid grid-cols-1 gap-0">
              <div className="min-w-0 border-b border-slate-800 p-5">
                <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <p className="text-[9px] font-black uppercase tracking-widest text-slate-500">
                      Source Code
                    </p>
                    <p className="mt-1 text-xs font-bold text-white">
                      Select language and write your implementation
                    </p>
                  </div>

                  <select
                    value={language}
                    onChange={(event) => {
                      const nextLanguage = event.target.value;

                       setCode((currentCode) => {
                        const isStarterCode = Object.values(
                        LANGUAGE_STARTERS
                         ).includes(currentCode);

                        if (!currentCode.trim() || isStarterCode) {
                        return LANGUAGE_STARTERS[nextLanguage] || '';
                   }

                      return currentCode;
                      });

                       setLanguage(nextLanguage);
                       }}
                    className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-amber-400 outline-none focus:border-amber-500"
                    aria-label="Programming language"
                  >
                    {SUPPORTED_LANGUAGES.map((item) => (
                      <option key={item.value} value={item.value}>
                        {item.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="overflow-hidden rounded-xl border border-slate-800 bg-slate-950">
                  <div className="flex items-center justify-between border-b border-slate-800 px-4 py-3">
                    <span className="text-[10px] font-bold text-slate-500">
                      {SUPPORTED_LANGUAGES.find((item) => item.value === language)?.label || language}
                    </span>
                    <span className="text-[9px] text-slate-600">
                      Maximum 64 KB
                    </span>
                  </div>

                  <textarea
                    value={code}
                    onChange={(event) => setCode(event.target.value)}
                    spellCheck="false"
                    aria-label="Source code editor"
                    placeholder={`Write your ${SUPPORTED_LANGUAGES.find((item) => item.value === language)?.label || language} code here...`}
                    className="min-h-[380px] w-full resize-y bg-slate-950 p-4 font-mono text-xs leading-6 text-emerald-300 outline-none placeholder:text-slate-700"
                  />

                  <div className="border-t border-slate-800 px-4 py-2 text-right text-[9px] text-slate-600">
                    {new TextEncoder().encode(code).length} / 65536 bytes
                  </div>
                </div>

                <div className="mt-4">
                  <label className="mb-2 block text-[9px] font-black uppercase tracking-widest text-slate-500">
                    Standard Input (Optional)
                  </label>
                  <textarea
                    value={inputData}
                    onChange={(event) => setInputData(event.target.value)}
                    placeholder="Enter input for your program..."
                    className="min-h-[90px] w-full rounded-xl border border-slate-800 bg-slate-950 p-4 font-mono text-xs text-slate-300 outline-none focus:border-amber-500"
                  />
                  <p className="mt-1 text-right text-[9px] text-slate-600">
                    {new TextEncoder().encode(inputData).length} / 16384 bytes
                  </p>
                </div>

                <button
                  type="button"
                  onClick={handleAnalyze}
                  disabled={loading || !code.trim() || !selectedProjectId}
                  className="mt-5 w-full rounded-xl bg-amber-500 px-5 py-4 text-xs font-black uppercase tracking-widest text-slate-950 transition hover:bg-amber-400 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  {loading ? 'Analyzing Code...' : 'Run Code Review'}
                </button>

                {!selectedProjectId && (
                  <p className="mt-2 text-center text-[10px] text-amber-500">
                    Create or select a project before running a review.
                  </p>
                )}
              </div>

              <div id="analysis-results" className="p-5 scroll-mt-24">
                <div className="mb-4">
                  <p className="text-[9px] font-black uppercase tracking-widest text-slate-500">
                    Analysis Results
                  </p>
                  <p className="mt-1 text-xs font-bold text-white">
                    Execution and review report
                  </p>
                </div>

                {loading ? (
                  <div className="flex min-h-[300px] flex-col items-center justify-center">
                    <div className="h-9 w-9 animate-spin rounded-full border-2 border-slate-700 border-t-amber-500" />
                    <p className="mt-4 text-xs font-bold text-slate-300">
                      Analyzing your source code...
                    </p>
                    <p className="mt-2 text-[10px] text-slate-600">
                      Execution and AI review may take a few moments.
                    </p>
                  </div>
                ) : result ? (
                  <div className="space-y-4">
                    <div className="grid grid-cols-2 gap-3">
                     <ScoreCard
    title={executionSkipped
        ? 'Static Quality Score'
        : 'Platform Score'}
    value={currentScore}
    description={executionSkipped
        ? 'Based on estimated performance, security and maintainability. Runtime correctness not evaluated.'
        : 'Score returned by the platform.'}
    highlight
/>
                     <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
  <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
    Execution Time
  </p>

<p> {executionSkipped
  ? 'Not measured'
  : executionDuration !== null &&
    executionDuration !== '' &&
    Number.isFinite(Number(executionDuration))
    ? `${Number(executionDuration).toFixed(2)} ms`
    : 'N/A'}
  </p>

  <p className="mt-2 text-[10px] leading-relaxed text-slate-500">
   {executionSkipped
  ? 'Repository source reviewed without runtime execution.'
  : 'Total execution duration, including sandbox overhead.'}
  </p>
</div>
                    </div>

                    <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
                      <div className="mb-3 flex items-center justify-between">
                        <p className="text-[9px] font-black uppercase tracking-widest text-slate-500">
                          Execution Status
                        </p>
                       <span
                 className={`rounded-lg px-2 py-1 text-[9px] font-black uppercase ${
    executionPassed
        ? 'bg-emerald-950 text-emerald-400'
        : executionSkipped || executionStatus === 'UNKNOWN'
        ? 'bg-slate-800 text-slate-400'
        : 'bg-red-950 text-red-400'
}`}
       >
  {executionStatus.replaceAll('_', ' ')}
</span>
                      </div>

                      <pre className="max-h-48 overflow-auto whitespace-pre-wrap break-words font-mono text-xs leading-6 text-emerald-300">
                         {result.compilerConsoleOutput ||
                    result.consoleLogs ||
                   result.executionMetrics?.consoleLogs ||
                   result.output ||
                  'No console output.'}
                      </pre>
                    </div>

                    <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
                      <p className="mb-2 text-[9px] font-black uppercase tracking-widest text-slate-500">
                        Complexity Analysis
                      </p>
                      <p className="text-sm font-black text-amber-400">
                        {getComplexity(result.analysisMetrics || result)}
                      </p>
                      <p className="mt-2 text-[10px] leading-relaxed text-slate-500">
                        {result.analysisMetrics?.reason || result.reason || 'Complexity estimation is heuristic.'}
                      </p>
                    </div>
                    {/* Platform and AI Scores */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">

       {/*  <div className="rounded-xl border border-slate-800 bg-slate-950 p-5">
            <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
            Platform Score
           </p>
          <p className="mt-2 text-4xl font-black text-amber-400">
             {currentScore ?? '—'}
            <span className="ml-1 text-sm text-slate-500">/100</span>
            </p>
          </div>
 */}
          <div className="rounded-xl border border-slate-800 bg-slate-950 p-5">
           <p className="text-[9px] font-bold uppercase tracking-widest text-slate-500">
            AI Quality Score
          </p>
       <p className="mt-2 text-4xl font-black text-emerald-400">
        {result.aiScore ?? '—'}
       <span className="ml-1 text-sm text-slate-500">/100</span>
    </p>
  </div>

                      {/* Phase 5: Download Report + Time/Space Complexity + Code Explanation */}
                    <div className="rounded-xl border border-slate-800 bg-slate-950 p-4 space-y-3">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <p className="text-[9px] font-black uppercase tracking-widest text-amber-400">
                          AI Tech Lead Deep Insights
                        </p>
                        {getId(result) && (
                          <button
                            type="button"
                            onClick={() => handleDownloadReport(result)}
                            className="rounded-lg bg-amber-500 px-3 py-1.5 text-[10px] font-black uppercase tracking-wider text-slate-950 hover:bg-amber-400"
                          >
                            Download Report (.md)
                          </button>
                        )}
                      </div>

                      <div className="grid grid-cols-2 gap-2 text-[11px]">
                        <div className="rounded-lg border border-slate-800 bg-slate-900 p-2.5">
                          <span className="text-slate-500 block text-[9px] uppercase">Estimated Time</span>
                          <span className="font-mono font-bold text-sky-400">{result.estimatedTimeComplexity || getComplexity(result)}</span>
                        </div>
                        <div className="rounded-lg border border-slate-800 bg-slate-900 p-2.5">
                          <span className="text-slate-500 block text-[9px] uppercase">Estimated Space</span>
                          <span className="font-mono font-bold text-emerald-400">{result.estimatedSpaceComplexity || 'Not measured'}</span>
                        </div>
                      </div>

                      {result.codeExplanation && (
                        <div className="rounded-lg border border-slate-800 bg-slate-900 p-3 text-xs text-slate-300">
                          <p className="text-[9px] font-black uppercase tracking-wider text-slate-500 mb-1">Plain-English Code Explanation</p>
                          {result.codeExplanation}
                        </div>
                      )}
                    </div>

                    {/* Phase 5: Structured AI Bug Detection Cards */}
                    {Array.isArray(result.bugsDetected) && result.bugsDetected.length > 0 && (
                      <div className="rounded-xl border border-red-900/50 bg-slate-950 p-4 space-y-2.5">
                        <p className="text-[9px] font-black uppercase tracking-widest text-red-400">
                          AI Bug Detection ({result.bugsDetected.length})
                        </p>
                        {result.bugsDetected.map((bug, idx) => (
                          <div key={idx} className="rounded-lg border border-slate-800 bg-slate-900 p-3 text-xs space-y-1">
                            <div className="flex items-center justify-between">
                              <span className="font-bold text-white">{bug.title}</span>
                              <span className={`rounded px-2 py-0.5 text-[9px] font-black ${
                                bug.severity === 'HIGH' ? 'bg-red-950 text-red-400' : 'bg-amber-950 text-amber-400'
                              }`}>{bug.severity || 'MEDIUM'}</span>
                            </div>
                            <p className="text-slate-400 text-[11px]">{bug.explanation}</p>
                            {bug.fix && <p className="text-emerald-400 text-[11px] font-mono">Fix: {bug.fix}</p>}
                          </div>
                        ))}
                      </div>
                    )}

                    {/* Phase 5: Security Vulnerabilities & Refactoring Suggestions */}
                    {((Array.isArray(result.securityVulnerabilities) && result.securityVulnerabilities.length > 0) ||
                      (Array.isArray(result.refactoringSuggestions) && result.refactoringSuggestions.length > 0)) && (
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        <div className="rounded-xl border border-slate-800 bg-slate-950 p-4 space-y-1.5">
                          <p className="text-[9px] font-black uppercase tracking-widest text-rose-400">AI Security Audit (Heuristic)</p>
                          {(result.securityVulnerabilities || []).map((s, i) => (
                            <p key={i} className="text-[11px] text-slate-300">• {s}</p>
                          ))}
                        </div>
                        <div className="rounded-xl border border-slate-800 bg-slate-950 p-4 space-y-1.5">
                          <p className="text-[9px] font-black uppercase tracking-widest text-sky-400">Refactoring Suggestions</p>
                          {(result.refactoringSuggestions || []).map((r, i) => (
                            <p key={i} className="text-[11px] text-slate-300">• {r}</p>
                          ))}
                        </div>
                      </div>
                    )}

                    {/* Phase 5: Side-by-Side Before vs After Improved Code Comparison */}
                    {result.improvedCode && (
                      <div className="rounded-xl border border-emerald-900/50 bg-slate-950 p-4 space-y-3">
                        <div className="flex items-center justify-between">
                          <p className="text-[9px] font-black uppercase tracking-widest text-emerald-400">
                            Before vs. After AI Refactored Code
                          </p>
                          <button
                            type="button"
                            onClick={async () => {
  setErrorMessage('');
  setNoticeMessage('');

  try {
    if (!navigator.clipboard?.writeText) {
      throw new Error('Clipboard access is unavailable.');
    }

    await navigator.clipboard.writeText(
      result.improvedCode
    );

    setNoticeMessage(
      'Improved code copied to clipboard!'
    );
  } catch (error) {
    setErrorMessage(
      'Unable to copy automatically. Please copy the improved code manually.'
    );
  }
}}
                            className="rounded-lg border border-slate-700 px-2.5 py-1 text-[10px] font-bold text-emerald-400 hover:bg-slate-900"
                          >
                            Copy Improved Code
                          </button>
                        </div>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                          <div>
                            <p className="mb-1 text-[9px] font-bold uppercase text-slate-500">Original (Before)</p>
                            <pre className="max-h-56 overflow-auto rounded-lg border border-slate-800 bg-slate-900 p-3 font-mono text-[11px] text-slate-400">
                              {result.submittedCode || code}
                            </pre>
                          </div>
                          <div>
                            <p className="mb-1 text-[9px] font-bold uppercase text-emerald-500">AI Improved (After)</p>
                            <pre className="max-h-56 overflow-auto rounded-lg border border-emerald-900/40 bg-slate-900 p-3 font-mono text-[11px] text-emerald-300">
                              {result.improvedCode}
                            </pre>
                          </div>
                        </div>
                      </div>
                    )}
                  

</div>

                    <div className="rounded-xl border border-slate-800 bg-slate-950 p-4">
                      <p className="mb-3 text-[9px] font-black uppercase tracking-widest text-slate-500">
                        AI Engineering Feedback
                      </p>
                      <div className="whitespace-pre-wrap text-xs leading-6 text-slate-300">
                        {aiFeedback || 'AI feedback was not returned for this review.'}
                      </div>
                    </div>
                  </div>
                ) : (
                  <div className="flex min-h-[400px] items-center justify-center rounded-xl border border-dashed border-slate-800 text-center">
                    <div className="max-w-xs">
                      <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-xl border border-slate-800 bg-slate-950 text-xl text-amber-500">
                        {'</>'}
                      </div>
                      <p className="mt-4 text-sm font-bold text-slate-300">
                        Ready for code analysis
                      </p>
                      <p className="mt-2 text-[10px] leading-relaxed text-slate-600">
                        Select a project, choose a programming language and run your first code review.
                      </p>
                    </div>
                  </div>
                )}
              </div>
            </div>
          )}

          {activeTab === 'history' && (
            <div className="p-5">
              <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h4 className="text-sm font-black text-white">Review History</h4>
                  <p className="mt-1 text-[10px] text-slate-500">
                    Previous code review records.
                  </p>
                </div>

                <button
                  type="button"
                  onClick={fetchHistory}
                  className="rounded-lg border border-slate-800 px-3 py-2 text-[10px] font-bold text-slate-400 hover:text-white"
                >
                  Refresh
                </button>
              </div>

              {filteredHistory.length > 0 ? (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[550px] text-left">
                    <thead>
                      <tr className="border-b border-slate-800 text-[9px] uppercase tracking-wider text-slate-600">
                        <th className="px-3 py-3">Review</th>
                        <th className="px-3 py-3">Language</th>
                        <th className="px-3 py-3">Score</th>
                        <th className="px-3 py-3">Complexity</th>
                        <th className="px-3 py-3">Date</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredHistory.map((item, index) => (
                        <tr
                          key={getId(item) || index}
                          className="border-b border-slate-800/70 text-xs transition hover:bg-slate-950/50"
                        >
                          <td className="px-3 py-4 font-bold text-slate-300">
                            Review #{filteredHistory.length - index}
                          </td>
                          <td className="px-3 py-4 text-slate-400">
                           {item.programmingLanguage || item.language || 'Unknown'}
                          </td>
                          <td className="px-3 py-4 font-black text-amber-400">
                            {getScore(item) ?? 'N/A'}
                          </td>
                          <td className="px-3 py-4 text-slate-400">
                            {getComplexity(item.analysisMetrics || item)}
                          </td>
                          <td className="px-3 py-4 text-[10px] text-slate-500">
                            {formatDate(item.createdAt || item.timestamp)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="rounded-xl border border-dashed border-slate-800 py-16 text-center">
                  <p className="text-sm font-bold text-slate-400">
                    No reviews found
                  </p>
                  <p className="mt-2 text-[10px] text-slate-600">
                    Your completed reviews will appear here.
                  </p>
                </div>
              )}
            </div>
          )}
        </section>

        <footer className="mt-8 flex flex-col justify-between gap-2 border-t border-slate-800 py-5 text-[9px] text-slate-600 sm:flex-row">
          <span>AI Tech Lead · Code Intelligence Platform</span>
          <span>Multi-language execution · Docker sandbox · AI review</span>
        </footer>
      </main>
    </div>
  );
}

export default App;