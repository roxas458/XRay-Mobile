#include "StdAfx.h"
#include "PHInterpolation.h"
#include "PHDynamicData.h"
#include "Physics.h"
#include "MathUtils.h"
#include "ph_valid_ode.h"

extern CPHWorld* ph_world;

namespace
{
float interpolation_weight()
{
    if (!ph_world || !_valid(fixed_step) || fixed_step <= 0.f ||
        !_valid(ph_world->m_frame_time))
        return 1.f;
    return clampr(ph_world->m_frame_time / fixed_step, 0.f, 1.f);
}

// Read ODE scalars explicitly: do not alias an ODE array as an engine vector.
bool read_position(const dReal* pos, Fvector& out)
{
    if (!pos || !_valid(pos[0]) || !_valid(pos[1]) || !_valid(pos[2]))
        return false;
    out.set(pos[0], pos[1], pos[2]);
    return _valid(out);
}

bool read_rotation(const dReal* q, Fquaternion& out)
{
    if (!q || !_valid(q[0]) || !_valid(q[1]) || !_valid(q[2]) || !_valid(q[3]))
        return false;
    Fquaternion candidate;
    candidate.set(-q[0], q[1], q[2], q[3]);
    const float length_squared = candidate.magnitude();
    if (!_valid(length_squared) || length_squared <= EPS_S * EPS_S)
        return false;
    candidate.normalize();
    out = candidate;
    return true;
}
}

CPHInterpolation::CPHInterpolation()
{
    m_body = NULL;
    qPositions.fill_in(Fvector().set(0.f, 0.f, 0.f));
    qRotations.fill_in(Fquaternion().identity());
}

void CPHInterpolation::SetBody(dBodyID body)
{
    m_body = body;
    Fvector p = {0.f, 0.f, 0.f};
    Fquaternion q;
    q.identity();
    if (m_body)
    {
        if (!read_position(dBodyGetPosition(m_body), p))
            p.set(0.f, 0.f, 0.f);
        read_rotation(dBodyGetQuaternion(m_body), q);
    }
    qPositions.fill_in(p);
    qRotations.fill_in(q);
}

void CPHInterpolation::UpdatePositions()
{
    if (!m_body)
        return;
    Fvector p;
    if (!read_position(dBodyGetPosition(m_body), p))
        p = qPositions[1];
    qPositions.push_back(p);
}

void CPHInterpolation::UpdateRotations()
{
    if (!m_body)
        return;
    Fquaternion fQ;
    if (!read_rotation(dBodyGetQuaternion(m_body), fQ))
        fQ = qRotations[1];
    qRotations.push_back(fQ);
}

void CPHInterpolation::InterpolatePosition(Fvector& pos)
{
    const float t = interpolation_weight();
    pos.lerp(qPositions[0], qPositions[1], t);
}

void CPHInterpolation::InterpolateRotation(Fmatrix& rot)
{
    Fquaternion q;
    const float t = interpolation_weight();
    q.slerp(qRotations[0], qRotations[1], t);
    rot.rotation(q);
}

void CPHInterpolation::ResetPositions()
{
    if (!m_body)
        return;
    Fvector p;
    if (!read_position(dBodyGetPosition(m_body), p))
        p = qPositions[1];
    qPositions.fill_in(p);
}

void CPHInterpolation::ResetRotations()
{
    if (!m_body)
        return;
    Fquaternion fQ;
    if (!read_rotation(dBodyGetQuaternion(m_body), fQ))
        fQ = qRotations[1];
    qRotations.fill_in(fQ);
}

void CPHInterpolation::GetRotation(Fquaternion& q, u16 num)
{
    if (!m_body)
        return;
    q.set(qRotations[num]);
}

void CPHInterpolation::GetPosition(Fvector& p, u16 num)
{
    if (!m_body)
        return;
    p.set(qPositions[num]);
}
void CPHInterpolation::SetPosition(const Fvector& p, u16 num)
{
    if (!m_body)
        return;
    qPositions[num].set(p);
}

void CPHInterpolation::SetRotation(const Fquaternion& q, u16 num)
{
    if (!m_body)
        return;
    qRotations[num] = q;
}
