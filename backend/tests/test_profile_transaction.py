from types import SimpleNamespace
from google.cloud import firestore as sdk
from app.firestore import LiveFirestoreAdapter


def test_live_adapter_noop_uses_one_read_zero_writes(monkeypatch):
    """Exercise the adapter callback with a synchronous transaction double, no ADC/network."""
    rows, writes, reads = {}, [], []
    class Ref:
        def get(self, transaction, timeout):
            reads.append(1)
            return SimpleNamespace(exists=bool(rows), to_dict=lambda: dict(rows))
    class Tx:
        def set(self, ref, patch, merge):
            assert merge
            writes.append(dict(patch))
            rows.update({k: ('2026-01-01T00:00:00Z' if v is sdk.SERVER_TIMESTAMP else v) for k, v in patch.items()})
    monkeypatch.setattr(sdk, 'transactional', lambda fn: fn)
    store = LiveFirestoreAdapter()
    store._client = SimpleNamespace(collection=lambda _: SimpleNamespace(document=lambda _: Ref()), transaction=lambda max_attempts: Tx())
    form = dict(shopName='Cotton', city='Pune', ownerName='Owner', preferredDialect='hi-IN')
    store.upsert_profile('owner', form)
    assert (len(reads),len(writes)) == (1,1)
    assert store.upsert_profile('owner', form)['uid'] == 'owner'
    assert (len(reads),len(writes)) == (2,1)
    store.upsert_profile('owner', dict(form, city='Mumbai'))
    assert set(writes[-1]) == {'city','updatedAt'}
    assert (len(reads),len(writes)) == (3,2)
