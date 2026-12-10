#include "StdAfx.h"
#include "PHContactBodyEffector.h"
#include "ExtendedGeom.h"
#include "tri-colliderknoopc/dTriList.h"
#include "PhysicsCommon.h"
#include "MathUtilsOde.h"
#include "ph_valid_ode.h"

void CPHContactBodyEffector::Init(dBodyID body, const dContact& contact, SGameMtl* material)
{
    CPHBaseBodyEffector::Init(body);
    m_contact = contact;
    m_recip_flotation = 1.f - material->fFlotationFactor;
    m_material = material;
}
void CPHContactBodyEffector::Merge(const dContact& contact, SGameMtl* material)
{
    m_recip_flotation = _max(1.f - material->fFlotationFactor, m_recip_flotation);
    // m_contact.geom.normal[0]+=contact.geom.normal[0];
    // m_contact.geom.normal[1]+=contact.geom.normal[1];
    // m_contact.geom.normal[2]+=contact.geom.normal[2];
}

void CPHContactBodyEffector::Apply()
{
    if (!m_body) return;
    // The body's temporary effector pointer must be cleared on every exit.
    struct ClearBodyData { dBodyID body; ~ClearBodyData() { dBodySetData(body, NULL); } } cleanup{m_body};
    if (!m_material || !_valid(fixed_step) || fixed_step <= 0.f || !_valid(m_recip_flotation))
        return;
    const dReal* linear_velocity = dBodyGetLinearVel(m_body);
    if (!dV_valid(linear_velocity)) return;
    dReal linear_velocity_smag = dDOT(linear_velocity, linear_velocity);
    if (!_valid(linear_velocity_smag) || linear_velocity_smag < 0.f) return;
    dReal linear_velocity_mag = _sqrt(linear_velocity_smag);
    dReal effect = 10000.f * m_recip_flotation * m_recip_flotation;
    dMass mass;
    dBodyGetMass(m_body, &mass);
    if (!_valid(mass.mass) || mass.mass <= 0.f || !_valid(effect)) return;
    dReal l_air = linear_velocity_mag * effect; // force/velocity !!!
    if (l_air > mass.mass / fixed_step)
        l_air = mass.mass / fixed_step; // validate

    if (!_valid(l_air)) return;
    if (!fis_zero(l_air))
    {
        dVector3 force = {-linear_velocity[0] * l_air, -linear_velocity[1] * l_air, -linear_velocity[2] * l_air, 0.f};

        if (!m_material->Flags.is(SGameMtl::flPassable))
        {
            dVector3& norm = m_contact.geom.normal;
            if (!dV_valid(norm)) return;
            accurate_normalize(norm);
            dReal prg = 1.f * dDOT(force, norm); //+dDOT(linear_velocity,norm)*m.mass/fixed_step
            force[0] -= prg * norm[0];
            force[1] -= prg * norm[1];
            force[2] -= prg * norm[2];
        }
        if (dV_valid(force))
            dBodyAddForce(m_body, force[0], force[1], force[2]);
    }
}
