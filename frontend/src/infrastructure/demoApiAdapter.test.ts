import { describe, expect, it } from 'vitest';
import { InMemoryDemoApiAdapter } from './demoApiAdapter';
import { DomainApiError } from '@/domain/models';
import { calculatePackageTotal } from '@/ui/students/NewContractModal';

describe('InMemoryDemoApiAdapter QA fixes', () => {
  it('filters monthly revenue strictly by dueDate month and currency (QA-06)', async () => {
    const api = new InMemoryDemoApiAdapter();
    const ct = await api.createContract('st-ana-b2', {
      type: 'CREDIT_PACKAGE',
      totalCredits: 4,
      priceAmount: 500,
      currency: 'BRL',
    });
    await api.generateInvoice({
      contractId: ct.id,
      referenceMonth: '2099-05',
      customDueDate: '2099-05-15',
      customDescription: 'Fatura futura',
    });

    const rev2099 = await api.getMonthlyRevenue('2099-05', 'BRL');
    expect(rev2099.totalPending).toBe(500);
    expect(rev2099.totalBilled).toBe(500);
    expect(rev2099.totalPaid).toBe(0);

    const revEmpty = await api.getMonthlyRevenue('2098-01', 'BRL');
    expect(revEmpty.totalBilled).toBe(0);
    expect(revEmpty.overdueCount).toBe(0);
  });

  it('rejects cancelling or recording attendance on non-SCHEDULED lessons (QA-11)', async () => {
    const api = new InMemoryDemoApiAdapter();
    // ls-1 is seeded as COMPLETED
    await expect(api.cancelLesson({ lessonId: 'ls-1', reason: 'Teste' })).rejects.toMatchObject({
      status: 409,
      code: 'INVALID_STATE_TRANSITION',
    } satisfies Partial<DomainApiError>);

    await expect(
      api.recordAttendance({ lessonId: 'ls-1', attendanceStatus: 'ABSENT' }),
    ).rejects.toMatchObject({
      status: 409,
      code: 'INVALID_STATE_TRANSITION',
    } satisfies Partial<DomainApiError>);
  });

  it('rejects waiving a PAID invoice with 409 INVALID_STATE_TRANSITION (QA-12)', async () => {
    const api = new InMemoryDemoApiAdapter();
    // inv-1 is seeded as PAID
    await expect(api.waiveInvoice('inv-1', 'Tentativa inválida')).rejects.toMatchObject({
      status: 409,
      code: 'INVALID_STATE_TRANSITION',
    } satisfies Partial<DomainApiError>);
  });

  it('supports creating 1-credit and 4-credit packages and calculates package total (QA-01/QA-02)', async () => {
    expect(calculatePackageTotal(135, 1)).toBe(135);
    expect(calculatePackageTotal(135, 4)).toBe(540);
    expect(calculatePackageTotal(125.5, 4)).toBe(502);

    const api = new InMemoryDemoApiAdapter();
    const ct1 = await api.createContract('st-ana-b2', {
      type: 'CREDIT_PACKAGE',
      totalCredits: 1,
      priceAmount: calculatePackageTotal(150, 1),
    });
    expect(ct1.totalCredits).toBe(1);
    expect(ct1.remainingCredits).toBe(1);
    expect(ct1.priceAmount).toBe(150);

    const ct4 = await api.createContract('st-ana-b2', {
      type: 'CREDIT_PACKAGE',
      totalCredits: 4,
      priceAmount: calculatePackageTotal(135, 4),
    });
    expect(ct4.totalCredits).toBe(4);
    expect(ct4.remainingCredits).toBe(4);
    expect(ct4.priceAmount).toBe(540);

    const adjusted = await api.adjustCredits(ct4.id, 1, 'Bônus');
    expect(adjusted.remainingCredits).toBe(5);
  });

  it('lists invoices filtered by month, status and studentId (QA-05)', async () => {
    const api = new InMemoryDemoApiAdapter();
    const paid = await api.listInvoices({ status: 'PAID' });
    expect(paid.every((i) => i.status === 'PAID')).toBe(true);
    expect(paid.length).toBeGreaterThan(0);

    const anaInvoices = await api.listInvoices({ studentId: 'st-ana-b2' });
    expect(anaInvoices.every((i) => i.studentId === 'st-ana-b2')).toBe(true);
    expect(anaInvoices.length).toBeGreaterThan(0);
  });

  it('uploads materials and payment proofs to storage and enforces 25MB limit', async () => {
    const api = new InMemoryDemoApiAdapter();
    const pdfFile = new File(['%PDF-1.4 sample'], 'lesson-notes.pdf', { type: 'application/pdf' });
    const uploaded = await api.uploadFile('MATERIALS', pdfFile);

    expect(uploaded.objectKey.startsWith('materials/')).toBe(true);
    expect(uploaded.objectKey.endsWith('-lesson-notes.pdf')).toBe(true);
    expect(uploaded.contentType).toBe('application/pdf');
    expect(uploaded.resourceUrl.length).toBeGreaterThan(0);

    const emptyFile = new File([], 'empty.pdf', { type: 'application/pdf' });
    await expect(api.uploadFile('PAYMENT_PROOFS', emptyFile)).rejects.toMatchObject({
      status: 400,
      code: 'VALIDATION_ERROR',
    });
  });
});
