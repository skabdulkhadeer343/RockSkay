import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Globe, Plus, Search } from 'lucide-react';
import { companyApi } from '../../api/company';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { toApiError } from '../../lib/apiClient';
import { Card, EmptyState, Pagination, Spinner } from '../../components/ui/Feedback';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { Input, Textarea } from '../../components/ui/FormField';
import { Modal } from '../../components/ui/Modal';

export function CompaniesPage() {
  const [queryInput, setQueryInput] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [page, setPage] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({ name: '', website: '', industry: '', description: '' });

  const { isRecruiter } = useAuth();
  const { showToast } = useToast();
  const queryClient = useQueryClient();

  const listQuery = useQuery({
    queryKey: ['companies', appliedQuery, page],
    queryFn: () => companyApi.list({ q: appliedQuery || undefined, page, size: 12 }),
  });

  const mineQuery = useQuery({
    queryKey: ['companies-mine'],
    queryFn: companyApi.getMine,
  });

  const createMutation = useMutation({
    mutationFn: () =>
      companyApi.create({
        name: form.name,
        website: form.website || undefined,
        industry: form.industry || undefined,
        description: form.description || undefined,
      }),
    onSuccess: () => {
      setCreateOpen(false);
      setForm({ name: '', website: '', industry: '', description: '' });
      queryClient.invalidateQueries({ queryKey: ['companies'] });
      queryClient.invalidateQueries({ queryKey: ['companies-mine'] });
      showToast('Company created! You are the owner.');
    },
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const joinMutation = useMutation({
    mutationFn: companyApi.requestToJoin,
    onSuccess: () => showToast('Join request sent! Waiting for owner approval.'),
    onError: (err) => showToast(toApiError(err).message, 'error'),
  });

  const myCompanyIds = new Set(mineQuery.data?.map((c) => c.id) ?? []);

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Companies</h1>
          <p className="mt-1 text-sm text-slate-500">
            Explore hiring teams or manage your own company workspace as a recruiter.
          </p>
        </div>
        {isRecruiter && (
          <Button onClick={() => setCreateOpen(true)}>
            <Plus className="h-4 w-4" /> Create company
          </Button>
        )}
      </div>

      {mineQuery.data && mineQuery.data.length > 0 && (
        <div className="space-y-3">
          <h2 className="text-sm font-semibold text-slate-700">My Companies</h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {mineQuery.data.map((c) => (
              <Link key={c.id} to={`/companies/${c.id}`}>
                <Card className="h-full p-5 transition-colors hover:border-indigo-300">
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-base font-semibold text-slate-900">{c.name}</h3>
                    <Badge tone="indigo">Member</Badge>
                  </div>
                  {c.industry && <p className="mt-1 text-xs text-slate-500">{c.industry}</p>}
                  <p className="mt-2 line-clamp-2 text-sm text-slate-600">{c.description}</p>
                  <p className="mt-3 text-xs font-medium text-indigo-600">Open workspace →</p>
                </Card>
              </Link>
            ))}
          </div>
        </div>
      )}

      <Card className="p-4">
        <search>
          <form
            onSubmit={(e: FormEvent) => {
              e.preventDefault();
              setPage(0);
              setAppliedQuery(queryInput);
            }}
            className="flex gap-3"
          >
            <div className="relative flex-1">
              <label htmlFor="company-search" className="visually-hidden">
                Search companies
              </label>
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                id="company-search"
                type="search"
                placeholder="Search companies by name..."
                value={queryInput}
                onChange={(e) => setQueryInput(e.target.value)}
                className="min-h-[42px] w-full rounded-lg border border-slate-300 bg-white pr-3 pl-9 text-sm focus:border-indigo-500 focus:outline-2 focus:outline-indigo-500/20"
              />
            </div>
            <Button type="submit">Search</Button>
          </form>
        </search>
      </Card>

      {listQuery.isLoading ? (
        <Spinner label="Loading companies..." />
      ) : listQuery.data?.data.length === 0 ? (
        <Card>
          <EmptyState
            icon={
              <img
                src="/assets/icon-company.jpg"
                alt=""
                className="h-12 w-12 object-contain mix-blend-multiply"
              />
            }
            title="No companies found"
            description={
              isRecruiter
                ? 'Create the first company page to start posting jobs.'
                : 'No companies match your search yet.'
            }
          />
        </Card>
      ) : (
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {listQuery.data?.data.map((c) => {
              const isMember = myCompanyIds.has(c.id);
              return (
                <Card key={c.id} className="flex flex-col justify-between p-5">
                  <div>
                    <Link
                      to={`/companies/${c.id}`}
                      className="text-base font-semibold text-slate-900 hover:text-indigo-600"
                    >
                      {c.name}
                    </Link>
                    {c.industry && <p className="mt-0.5 text-xs text-slate-500">{c.industry}</p>}
                    {c.website && (
                      <a
                        href={c.website}
                        target="_blank"
                        rel="noreferrer"
                        className="mt-1 inline-flex items-center gap-1 text-xs text-indigo-600 hover:underline"
                      >
                        <Globe className="h-3 w-3" /> Website
                      </a>
                    )}
                    {c.description && (
                      <p className="mt-2 line-clamp-3 text-sm text-slate-600">{c.description}</p>
                    )}
                  </div>

                  <div className="mt-4 flex items-center justify-between gap-2 border-t border-slate-100 pt-3">
                    <Link
                      to={`/companies/${c.id}`}
                      className="text-xs font-medium text-slate-600 hover:text-indigo-600"
                    >
                      View details
                    </Link>
                    {isRecruiter && !isMember && (
                      <Button variant="secondary" size="sm" onClick={() => joinMutation.mutate(c.id)}>
                        Request to join
                      </Button>
                    )}
                    {isMember && <Badge tone="emerald">Joined</Badge>}
                  </div>
                </Card>
              );
            })}
          </div>
          <Pagination
            page={page}
            totalPages={listQuery.data?.totalPages ?? 0}
            onPageChange={setPage}
          />
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create company page">
        <form
          onSubmit={(e: FormEvent) => {
            e.preventDefault();
            createMutation.mutate();
          }}
          className="space-y-3"
        >
          <Input
            label="Company name"
            required
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
          />
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Input
              label="Industry"
              placeholder="e.g., Software"
              value={form.industry}
              onChange={(e) => setForm({ ...form, industry: e.target.value })}
            />
            <Input
              label="Website"
              type="url"
              placeholder="https://example.com"
              value={form.website}
              onChange={(e) => setForm({ ...form, website: e.target.value })}
            />
          </div>
          <Textarea
            label="Description"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setCreateOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={createMutation.isPending}>
              Create company
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
